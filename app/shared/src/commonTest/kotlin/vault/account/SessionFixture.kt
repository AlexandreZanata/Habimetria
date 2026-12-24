package vault.account

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

internal const val USER = "11111111-1111-4111-8111-111111111111"
internal const val FAMILY = "22222222-2222-4222-8222-222222222222"
internal const val DEVICE = "33333333-3333-4333-8333-333333333333"
internal const val ORIGIN = "https://account.example.test"
internal const val SESSION_END = "2026-12-11T12:00:00Z"
internal fun pair(n: Int = 0) = SessionPair(('A' + n).toString().repeat(42) + "A", "hr1_" + ('D' + n).toString().repeat(42) + "A", FAMILY, USER, "Bearer", 900, SESSION_END)
internal fun identity(token: String = "fixture.identity.token") = GoogleAnswer.Identity(token, "N".repeat(43))

/** Test-only adapter. Production supplies Keystore/Keychain implementations. */
internal class MemoryVault : SessionVault {
    var record: StoredSession? = null
    var failPending = false
    var failActive = false
    var failErase = false
    /** As a phone locked by the person: nothing is read or saved. */
    var locked = false
    private val guard = Mutex()
    override suspend fun read() = guard.withLock { open(); record }
    override suspend fun compareAndSet(expected: StoredSession?, updated: StoredSession?) = guard.withLock {
        open()
        if (record != expected) return@withLock false
        if (updated != null && ((updated.refreshToken == null && failPending) || (updated.refreshToken != null && failActive))) throw SessionFailure("storage_unavailable")
        if (updated == null && failErase) throw SessionFailure("storage_locked")
        record = updated; true
    }
    override suspend fun erase() { guard.withLock { record = null } }
    private fun open() { if (locked) throw SessionFailure("storage_locked") }
}
internal class TestClock : SessionClock { var now = 0L; override fun millis() = now }
/** Answers the reachability question itself; the handler sees account requests only. */
internal class SessionFixture(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
    var ping: MockRequestHandleScope.() -> HttpResponseData = { respond("""{"ping":"pong"}""") }
    var pings = 0
    var now = Instant.parse("2026-12-01T12:00:00Z")
    val vault = MemoryVault()
    val clock = TestClock()
    val api = AccountApi(ORIGIN, MockEngine { request ->
        if (request.url.encodedPath != "/api/v1/ping") return@MockEngine handler(request)
        assertEquals(HttpMethod.Get, request.method)
        assertNull(request.headers[HttpHeaders.Authorization])
        pings++; ping()
    })
    val sessions = AccountSessions(api, vault, { DEVICE }, "android", "Fixture phone", clock) { now }
}
/** [date]: the clock of the server, when the answer says it. */
internal fun MockRequestHandleScope.refuse(status: HttpStatusCode, code: String, date: String? = null) =
    respond("""{"error":"$code","code":"$code"}""", status, headers {
        append(HttpHeaders.ContentType, "application/json")
        if (date != null) append(HttpHeaders.Date, date)
    })
internal fun MockRequestHandleScope.respondPair(n: Int = 0) = respond(Json.encodeToString(pair(n)), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
