package vault.account

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import kotlin.time.Instant

class SessionTransportTest {
    @Test fun unsafeOriginsNeverReceiveCredentials() = runTest {
        for (origin in listOf("http://remote.example.test", "https://user:secret@example.test", "$ORIGIN/path", "$ORIGIN?query=1", "$ORIGIN#fragment")) {
            var calls = 0
            val api = AccountApi(origin, MockEngine { calls++; respond("{}") })
            assertEquals("insecure_origin", assertFailsWith<SessionFailure> { api.enter(identity(), DEVICE, "android", "phone") }.code)
            assertEquals(0, calls); api.close()
        }
    }
    @Test fun everyRouteHasItsExactPathAndOnlySignedInOnesCarryTheAccess() = runTest {
        val calls = mutableListOf<String>()
        val access = pair().access
        val api = AccountApi(ORIGIN, MockEngine { request ->
            val path = request.url.encodedPath
            calls.add("${request.method.value} $path")
            assertNull(request.headers[HttpHeaders.Cookie])
            val public = path == "/api/v1/ping" || request.method == HttpMethod.Post
            assertEquals(if (public) null else "Bearer $access", request.headers[HttpHeaders.Authorization])
            when {
                request.method == HttpMethod.Delete -> respond("", HttpStatusCode.NoContent)
                request.method == HttpMethod.Post -> respondPair()
                path.endsWith("/profile") -> respond("""{"id":"$USER","email":"user@example.test","name":""}""")
                else -> respond("""{"sessions":[]}""")
            }
        })
        api.ping(); api.enter(identity(), DEVICE, "android", "phone"); api.refresh(pair().refresh, DEVICE)
        api.profile(access); api.devices(access); api.revoke(access, FAMILY); api.deleteAccount(access)
        assertEquals(listOf(
            "GET /api/v1/ping", "POST /api/v1/account/sessions/google", "POST /api/v1/account/sessions/refresh",
            "GET /api/v1/account/profile", "GET /api/v1/account/sessions", "DELETE /api/v1/account/sessions/$FAMILY",
            "DELETE /api/v1/account",
        ), calls)
        api.close()
    }
    @Test fun conflictsTellOnlyTheirKnownCode() = runTest {
        var body = ""
        val api = AccountApi(ORIGIN, MockEngine { respond(body, HttpStatusCode.Conflict) })
        suspend fun code(text: String): String { body = text; return assertFailsWith<SessionFailure> { api.deleteAccount(pair().access) }.code }
        for (known in listOf("email_in_use", "hosted_data", "session_limit"))
            assertEquals(known, code("""{"error":"$known","code":"$known"}"""))
        for (other in listOf("", "not json", "[]", """{"error":"hosted_data"}""", """{"code":"surprise"}""",
            """{"code":"hosted_data","more":"${"x".repeat(17000)}"}""")) assertEquals("invalid_response", code(other))
        api.close()
    }
    @Test fun aRefusedSessionTellsOnlyItsKnownCodeAndTheTimeOfTheServer() = runTest {
        var body = ""
        var date = "Fri, 11 Dec 2026 12:00:01 GMT"
        val api = AccountApi(ORIGIN, MockEngine { respond(body, HttpStatusCode.Unauthorized, headersOf(HttpHeaders.Date, date)) })
        suspend fun failure(text: String): SessionFailure { body = text; return assertFailsWith { api.refresh(pair().refresh, DEVICE) } }
        for (known in listOf("authentication_required", "session_ended")) {
            val e = failure("""{"error":"$known","code":"$known"}""")
            assertEquals(known, e.code); assertTrue(e.unauthorized)
            assertEquals(Instant.parse("2026-12-11T12:00:01Z"), e.at)
        }
        date = "soon"
        for (other in listOf("", "not json", """{"error":"session_ended"}""", """{"code":"hosted_data"}""")) {
            val e = failure(other)
            assertEquals("sign_in_required", e.code); assertTrue(e.unauthorized); assertNull(e.at)
        }
        api.close()
    }
    @Test fun redirectsAreNotFollowed() = runTest {
        var calls = 0
        val api = AccountApi(ORIGIN, MockEngine { calls++; respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "https://other.example.test/steal")) })
        assertFailsWith<SessionFailure> { api.enter(identity(), DEVICE, "android", "phone") }
        assertEquals(1, calls); api.close()
    }
    @Test fun originMismatchPreservesOtherServerRecord() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair() }
        val other = pair().stored("https://other.example.test", DEVICE)
        f.vault.record = other
        assertEquals("origin_mismatch", assertFailsWith<SessionFailure> { f.sessions.accessToken() }.code)
        assertEquals(other, f.vault.record); assertEquals(0, calls)
        f.sessions.close()
    }
    @Test fun boundResponseAndStorageRejectCorruption() = runTest {
        val api = AccountApi(ORIGIN, MockEngine { respond("x".repeat(17000)) })
        assertEquals("invalid_response", assertFailsWith<SessionFailure> { api.enter(identity(), DEVICE, "android", "phone") }.code)
        api.close()
        assertFailsWith<SessionFailure> { SessionEncoding.decode("not-json".encodeToByteArray()) }
        assertFalse(pair().toString().contains(pair().refresh))
        val record = pair().stored(ORIGIN, DEVICE)
        assertEquals(record, SessionEncoding.decode(SessionEncoding.encode(record)))
        assertFalse(record.toString().contains(record.refreshToken!!))
    }
}
