package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class AccountProfileTest {
    @Test fun profileUsesBearerAndRejectsAnotherUser() = runTest {
        var other = false
        val f = SessionFixture { request ->
            if (request.url.encodedPath.endsWith("/profile")) {
                assertEquals("Bearer ${pair().access}", request.headers[HttpHeaders.Authorization])
                val id = if (other) "44444444-4444-4444-8444-444444444444" else USER
                respond("""{"id":"$id","email":"user@example.test","name":"Example"}""", HttpStatusCode.OK)
            } else respondPair()
        }
        f.sessions.enter(identity())
        assertEquals(USER, f.sessions.profile().id)
        other = true
        assertEquals("invalid_response", assertFailsWith<SessionFailure> { f.sessions.profile() }.code)
        assertNotNull(f.vault.record)
        f.sessions.close()
    }
    // The clock of the phone may count too little, or an answer may take long.
    @Test fun aRefusedAccessIsRenewedAndTheSessionStays() = runTest {
        var refreshes = 0
        val f = SessionFixture { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("/refresh") -> { refreshes++; respondPair(1) }
                !path.endsWith("/profile") -> respondPair()
                request.headers[HttpHeaders.Authorization] == "Bearer ${pair(1).access}" ->
                    respond("""{"id":"$USER","email":"user@example.test","name":"Example"}""")
                else -> refuse(HttpStatusCode.Unauthorized, "authentication_required")
            }
        }
        f.sessions.enter(identity())
        assertEquals(USER, f.sessions.profile().id)
        assertEquals(1, refreshes); assertEquals(pair(1).refresh, f.vault.record?.refreshToken)
        f.sessions.close()
    }
    @Test fun onlyARefusedRenewalForgetsTheSession() = runTest {
        var renews = true
        val f = SessionFixture { request ->
            when {
                request.url.encodedPath.endsWith("/profile") -> respond("", HttpStatusCode.Unauthorized)
                renews -> respondPair()
                else -> refuse(HttpStatusCode.Unauthorized, "session_ended")
            }
        }
        f.sessions.enter(identity())
        assertEquals("service_unavailable", assertFailsWith<SessionFailure> { f.sessions.profile() }.code)
        assertNotNull(f.vault.record)
        renews = false
        assertEquals("sign_in_required", assertFailsWith<SessionFailure> { f.sessions.profile() }.code)
        assertNull(f.vault.record)
        assertNull(f.sessions.currentUser.value)
        f.sessions.close()
    }
}
