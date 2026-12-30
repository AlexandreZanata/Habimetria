package vault.google

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8
import kotlin.test.*
import vault.account.GoogleAnswer
import vault.account.GoogleNonce
import vault.drive.DRIVE_FILE_SCOPE
import vault.drive.DriveGrant

private const val CLIENT = "1-ios.apps.googleusercontent.com"
private const val SERVER = "1-web.apps.googleusercontent.com"
private const val REDIRECT = "com.googleusercontent.apps.1-ios:/oauth2callback"
private val nonce = GoogleNonce(ByteArray(32) { 2 })

class GoogleConsentTest {
    @Test fun identityUsesTheWebAudienceAndTheSharedNonceContract() = runTest {
        val f = Consent()
        f.reply = identity()
        val answer = assertIs<GoogleAnswer.Identity>(f.entry.ask())
        assertEquals(nonce.value, answer.nonce)
        assertEquals("openid email profile", f.auth["scope"])
        assertEquals("online", f.auth["access_type"])
        assertEquals(nonce.digest, f.auth["nonce"])
        assertEquals(SERVER, f.auth["audience"])
        assertEquals(SERVER, f.form["audience"])
        assertEquals(CLIENT, f.form["client_id"])
        assertEquals("S256", f.auth["code_challenge_method"])
        val verifier = f.form["code_verifier"]!!
        assertEquals(verifier.encodeUtf8().sha256().base64Url().trimEnd('='), f.auth["code_challenge"])
        assertEquals(REDIRECT, f.form["redirect_uri"])
        assertEquals("abc/def", f.form["code"])
        assertNull(f.form["client_secret"])
        assertNull(f.auth["code_verifier"])
        assertNull(f.secret)
        f.entry.forget()
        assertEquals(1, f.requests)
    }

    @Test fun wrongNonceOrAudienceNeverGoesToTheServer() = runTest {
        for (reply in listOf(identity(audience = CLIENT), identity(hash = nonce.value), "x".repeat(17000))) {
            val f = Consent()
            f.reply = reply
            assertEquals(GoogleAnswer.Interrupted, f.entry.ask())
        }
    }

    @Test fun closedOrUnrelatedCallbacksCannotSpendTheCode() = runTest {
        val f = Consent()
        f.callback = { null }
        assertEquals(GoogleAnswer.Closed, f.entry.ask())
        assertEquals(DriveGrant.Refused, f.drive.connect())
        f.callback = { "$REDIRECT?state=$it&error=access_denied" }
        assertEquals(DriveGrant.Refused, f.drive.connect())
        for (bad in listOf<(String) -> String>(
            { "different:/oauth2callback?state=$it&code=x" }, { "$REDIRECT?state=other&code=x" },
            { "$REDIRECT?state=$it&state=$it&code=x" }, { "$REDIRECT?state=$it&code=x&code=y" },
            { "$REDIRECT?state=$it&code=x#fragment" }, { "$REDIRECT?state=$it" },
        )) {
            f.callback = bad
            assertEquals(GoogleAnswer.Interrupted, f.entry.ask())
        }
        assertEquals(0, f.requests)
    }

    @Test fun driveRenewsSilentlyAndForgetsEvenWhenRevocationIsOffline() = runTest {
        val f = Consent()
        f.reply = """{"scope":"$DRIVE_FILE_SCOPE","access_token":"access","refresh_token":"secret"}"""
        val answer = assertIs<DriveGrant.Granted>(f.drive.connect())
        assertEquals("access", answer.token)
        assertNull(f.secret)
        answer.activate("user-1") {}
        assertEquals("secret", f.secret?.refreshToken)
        assertEquals(DRIVE_FILE_SCOPE, f.auth["scope"])
        assertEquals("offline", f.auth["access_type"])
        assertNull(f.auth["audience"])
        assertNull(f.auth["nonce"])
        f.entry.forget()
        f.drive.discard("access")
        f.reply = """{"access_token":"other","refresh_token":"new"}"""
        assertEquals("other", assertIs<DriveGrant.Granted>(f.drive.token(null)).token)
        assertEquals("secret", f.form["refresh_token"])
        assertEquals("new", f.secret?.refreshToken)
        assertEquals("user-1", f.secret?.permissionId)
        f.status = HttpStatusCode.ServiceUnavailable
        assertFalse(f.drive.revoke(null, "user-1"))
        assertEquals("new", f.form["token"])
        assertEquals("/revoke", f.lastPath)
        assertNull(f.secret)
        assertEquals(DriveGrant.NeedsUser, f.drive.token(null))
        assertEquals(1, f.browsers)
    }

    @Test fun aNewGrantStaysProvisionalUntilTheQueueCanBeWritten() = runTest {
        val f = Consent()
        f.reply = """{"scope":"$DRIVE_FILE_SCOPE","access_token":"second","refresh_token":"second-secret"}"""
        val first = DriveCredential("user-1", "first-secret")
        f.secret = first
        val answer = assertIs<DriveGrant.Granted>(f.drive.connect())
        assertSame(first, f.secret)
        assertFailsWith<IllegalStateException> {
            answer.activate("user-2") { error("queue unavailable") }
        }
        assertSame(first, f.secret)
        assertTrue(f.drive.revoke(null, "user-1"))
        assertEquals("first-secret", f.form["token"])
        assertNull(f.secret)
    }

    @Test fun disconnectDoesNotRevokeADifferentOwnerAfterInterruptedActivation() = runTest {
        val f = Consent()
        f.secret = DriveCredential("user-2", "other-account")
        assertFalse(f.drive.revoke(null, "user-1"))
        assertNull(f.secret)
        assertEquals(0, f.requests)
    }

    @Test fun missingScopeAndInvalidOrUnavailableGrantsAreDifferent() = runTest {
        val f = Consent()
        f.reply = """{"scope":"email","access_token":"access","refresh_token":"secret"}"""
        assertEquals(DriveGrant.Refused, f.drive.connect())
        assertNull(f.secret)
        f.secret = DriveCredential("user-1", "saved")
        f.status = HttpStatusCode.BadRequest
        f.reply = """{"error":"invalid_grant"}"""
        assertEquals(DriveGrant.NeedsUser, f.drive.token(null))
        f.reply = """{"error":"invalid_client"}"""
        assertEquals(DriveGrant.NotEnabled, f.drive.token(null))
        f.status = HttpStatusCode.Found
        f.reply = ""
        assertEquals(DriveGrant.Unreachable, f.drive.token(null))
        assertEquals(4, f.requests)
    }

    private fun identity(audience: String = SERVER, hash: String = nonce.digest): String {
        val claims = """{"aud":"$audience","nonce":"$hash"}""".encodeUtf8().base64Url().trimEnd('=')
        return """{"id_token":"header.$claims.signature"}"""
    }
}

private class Consent : DriveSecret {
    var callback: (String) -> String? = { "$REDIRECT?state=$it&code=abc%2Fdef" }
    var secret: DriveCredential? = null
    override fun read() = secret
    override fun write(value: DriveCredential) { secret = value }
    override fun erase() { secret = null }

    lateinit var auth: Parameters
    lateinit var form: Parameters
    lateinit var lastPath: String
    var reply = ""
    var status = HttpStatusCode.OK
    var browsers = 0
    var requests = 0
    private var next = 0
    private val google = GoogleOAuth(CLIENT, { ByteArray(32) { next.toByte() }.also { next++ } }, { address, scheme ->
        assertEquals(REDIRECT.substringBefore(':'), scheme)
        browsers++
        auth = Url(address).parameters
        callback(auth["state"]!!)
    }) {
        HttpClient(MockEngine { req ->
            requests++
            assertEquals(URLProtocol.HTTPS, req.url.protocol)
            assertEquals("oauth2.googleapis.com", req.url.host)
            assertEquals(HttpMethod.Post, req.method)
            assertTrue(req.url.parameters.isEmpty())
            form = parseQueryString(req.body.toByteArray().decodeToString())
            lastPath = req.url.encodedPath
            respond(reply, status, headersOf(HttpHeaders.Location, "https://other.example.test/"))
        }) { googleTransport() }
    }
    val entry = google.entry(SERVER)
    val drive = GoogleDriveAccess(google, this)
}
