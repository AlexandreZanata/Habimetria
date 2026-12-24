package vault.account

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

internal typealias Answer = MockRequestHandleScope.() -> HttpResponseData

internal val lost: Answer = { throw IllegalStateException("sensitive transport detail") }
/** The server knows neither the session nor, on a renewal, the account. */
internal val gone: Answer = { refuse(HttpStatusCode.Unauthorized, "authentication_required") }
/** The account exists; its session does not. */
internal val ended: Answer = { refuse(HttpStatusCode.Unauthorized, "session_ended") }

/** A server with one account; each test changes what its routes answer. */
internal class DeletionServer {
    var deletion: Answer = { respond("", HttpStatusCode.NoContent) }
    var refresh: Answer = { respondPair(1) }
    var profile: Answer = { respond("""{"id":"$USER","email":"user@example.test","name":"Example"}""") }
    var deletions = 0
    var refreshes = 0
    val f: SessionFixture = SessionFixture { request ->
        val path = request.url.encodedPath
        when {
            request.method == HttpMethod.Delete -> {
                assertEquals("/api/v1/account", path)
                assertEquals(true, marked()); deletions++; deletion()
            }
            path.endsWith("/profile") -> profile()
            path.endsWith("/refresh") -> { refreshes++; refresh() }
            else -> respondPair()
        }
    }
    /** A deletion asked in an earlier start of the app, whose answer was lost. */
    val asked = pair().stored(ORIGIN, DEVICE).copy(deletionAsked = true)

    fun marked() = f.vault.record?.deletionAsked
    suspend fun code(ask: suspend AccountSessions.() -> Unit) = assertFailsWith<SessionFailure> { f.sessions.ask() }.code
    fun forgotten() { assertNull(f.vault.record); assertNull(f.sessions.currentUser.value); assertNull(f.sessions.currentSession.value) }
}
