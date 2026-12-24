package vault.ui.account

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.awaitCancellation
import okio.IOException
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.SessionFailure
import vault.account.SessionVault
import vault.account.StoredSession

internal const val SERVICE = "https://account.example"
internal const val THIS_PHONE = "22222222-2222-4222-8222-222222222222"
internal const val OTHER_PHONE = "44444444-4444-4444-8444-444444444444"
private const val PERSON = "11111111-1111-4111-8111-111111111111"
private const val INSTALLATION = "33333333-3333-4333-8333-333333333333"
private const val SESSIONS = "/api/v1/account/sessions"

// The account service as the app sees it: one person with two phones. Tests
// switch the network off, refuse an entry or lose the answer of a deletion.
internal class FakeAccountService {
    var online = true
    var silent = false
    var exists = true

    // False when the session was ended somewhere else and the account is there.
    var sessionLives = true

    // What the clock of the server says in a refusal, for example past the end.
    var date: String? = null
    var refusal: Pair<HttpStatusCode, String>? = null
    var deletionRefusal: Pair<HttpStatusCode, String>? = null
    var losesDeletion = false
    var losesDeletionAnswer = false
    val asked = mutableListOf<String>()
    private val phones = mutableListOf(THIS_PHONE to "Motorola moto g54", OTHER_PHONE to "Samsung SM-A155M")

    val vault = MemoryVault()
    val sessions = sessionsOver(vault)

    // Another start of the app with what is saved on the phone.
    fun sessionsOver(vault: SessionVault) = AccountSessions(
        AccountApi(SERVICE, MockEngine { answer(it) }), vault, { INSTALLATION }, "android", "Motorola moto g54", clock = { 0 },
    )

    fun saved() = StoredSession(SERVICE, INSTALLATION, PERSON, THIS_PHONE, secret(), END)

    private suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        if (silent) awaitCancellation()
        if (!online) throw IOException("no signal")
        val path = request.url.encodedPath
        if (path != "/api/v1/ping") asked += "${request.method.value} $path"
        val refused = refusal
        return when {
            path == "/api/v1/ping" -> json("""{"ping":"pong"}""")
            refused != null -> refuse(refused.first, refused.second)
            path == "$SESSIONS/google" -> pair()
            !exists -> refuse(HttpStatusCode.Unauthorized, "authentication_required")
            // Only the renewal knows the reason; the other routes have none.
            !sessionLives -> refuse(HttpStatusCode.Unauthorized, if (path == "$SESSIONS/refresh") "session_ended" else "authentication_required")
            path == "$SESSIONS/refresh" -> pair()
            path == "/api/v1/account/profile" -> json("""{"id":"$PERSON","email":"ana@example.com","name":"Ana Souza"}""")
            path == SESSIONS -> json("""{"sessions":[${phones.joinToString { (id, label) -> phone(id, label) }}]}""")
            request.method == HttpMethod.Delete && path == "/api/v1/account" -> delete()
            request.method == HttpMethod.Delete -> {
                phones.removeAll { path.endsWith(it.first) }
                respond("", HttpStatusCode.NoContent)
            }
            else -> error("not expected: $path")
        }
    }

    private fun MockRequestHandleScope.delete(): HttpResponseData {
        deletionRefusal?.let { return refuse(it.first, it.second) }
        if (losesDeletion) throw IOException("lost before it arrived")
        exists = false
        if (losesDeletionAnswer) throw IOException("lost")
        return respond("", HttpStatusCode.NoContent)
    }

    private fun MockRequestHandleScope.pair() = json(
        """{"access_token":"${"A".repeat(43)}","refresh_token":"${secret()}","session_id":"$THIS_PHONE","user_id":"$PERSON",""" +
            """"token_type":"Bearer","expires_in":900,"refresh_expires_at":"$END"}""",
    )

    private fun phone(id: String, label: String) =
        """{"session_id":"$id","platform":"android","label":"$label","created_at":"$DAY","last_used_at":"$DAY","expires_at":"$END"}"""

    private fun secret() = "hr1_" + "R".repeat(43)

    private fun MockRequestHandleScope.json(text: String) = respond(text, HttpStatusCode.OK, JSON)

    private fun MockRequestHandleScope.refuse(status: HttpStatusCode, code: String) =
        respond("""{"error":"$code","code":"$code"}""", status, date?.let { headersOf(HttpHeaders.Date, it) } ?: JSON)

    private companion object {
        const val DAY = "2026-12-23T12:00:00Z"
        const val END = "2099-01-01T00:00:00Z"
        val JSON = headersOf(HttpHeaders.ContentType, "application/json")
    }
}

// The phone's protected storage. `failure` is what it answers to every call.
internal class MemoryVault(var record: StoredSession? = null) : SessionVault {
    var failure: String? = null
    var erasable = true

    override suspend fun read(): StoredSession? {
        refuse()
        return record
    }

    override suspend fun compareAndSet(expected: StoredSession?, updated: StoredSession?): Boolean {
        refuse()
        if (record != expected) return false
        record = updated
        return true
    }

    override suspend fun erase() {
        if (!erasable) throw SessionFailure("storage_unavailable")
        failure = null
        record = null
    }

    private fun refuse() = failure?.let { throw SessionFailure(it) }
}
