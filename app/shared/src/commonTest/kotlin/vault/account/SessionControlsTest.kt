package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class SessionControlsTest {
    @Test fun savedSessionPresenceHonorsOriginWithoutNetwork() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair() }
        assertFalse(f.sessions.hasSavedSession())
        f.vault.record = pair().stored(ORIGIN, DEVICE)
        assertTrue(f.sessions.hasSavedSession())
        f.vault.record = pair().stored("https://other.example.test", DEVICE)
        assertEquals("origin_mismatch", assertFailsWith<SessionFailure> { f.sessions.hasSavedSession() }.code)
        assertEquals(0, calls)
        f.sessions.close()
    }
    @Test fun thisPhoneIsKnownInTheListWhileItsSessionLasts() = runTest {
        val other = "55555555-5555-4555-8555-555555555555"
        fun row(id: String) = """{"session_id":"$id","platform":"android","label":"Phone","created_at":"a","last_used_at":"b","expires_at":"c"}"""
        val f = SessionFixture { request ->
            when {
                request.method == HttpMethod.Delete -> respond("", HttpStatusCode.NoContent)
                request.method == HttpMethod.Get -> respond("""{"sessions":[${row(other)},${row(FAMILY)}]}""")
                else -> respondPair()
            }
        }
        assertNull(f.sessions.currentSession.value)
        f.vault.record = pair().stored(ORIGIN, DEVICE)
        val rows = f.sessions.devices()
        assertEquals(FAMILY, rows.single { it.id == f.sessions.currentSession.value }.id)
        f.sessions.revokeDevice(other)
        assertEquals(FAMILY, f.sessions.currentSession.value); assertNotNull(f.vault.record)
        f.sessions.revokeDevice(FAMILY)
        assertNull(f.sessions.currentSession.value); assertNull(f.vault.record)
        f.sessions.close()
    }
    @Test fun staleCoordinatorCannotUseOrLogoutAnotherAccount() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair() }
        f.sessions.enter(identity())
        val other = pair().stored(ORIGIN, DEVICE).copy(userId = "44444444-4444-4444-8444-444444444444")
        f.vault.record = other
        assertEquals("session_changed", assertFailsWith<SessionFailure> { f.sessions.logout() }.code)
        assertEquals(other, f.vault.record); assertEquals(1, calls)
        f.sessions.close()
        val second = SessionFixture { calls++; respondPair() }
        second.sessions.enter(identity())
        second.vault.record = other
        assertEquals("session_changed", assertFailsWith<SessionFailure> { second.sessions.accessToken() }.code)
        assertEquals(other, second.vault.record); assertEquals(2, calls)
        second.sessions.close()
    }
    @Test fun logoutForgetsBeforeRemoteRequestAndReportsOffline() = runTest {
        lateinit var f: SessionFixture
        var deleted = false
        f = SessionFixture { request ->
            if (request.method == HttpMethod.Delete) {
                assertNull(f.vault.record)
                assertEquals("Bearer ${pair().access}", request.headers[HttpHeaders.Authorization])
                deleted = true; respond("", HttpStatusCode.NoContent)
            } else respondPair()
        }
        f.sessions.enter(identity())
        assertEquals(LogoutResult(true, true), f.sessions.logout())
        assertTrue(deleted); assertNull(f.sessions.currentUser.value); f.sessions.close()
        val offline = SessionFixture { throw IllegalStateException("offline") }
        offline.vault.record = pair().stored(ORIGIN, DEVICE)
        assertEquals(LogoutResult(true, false), offline.sessions.logout())
        assertNull(offline.vault.record); offline.sessions.close()
    }
    @Test fun revokedAccountClearsOnlyItsSavedGeneration() = runTest {
        var login = true
        val f = SessionFixture {
            if (login) { login = false; respondPair() }
            else respond("", HttpStatusCode.Unauthorized)
        }
        f.sessions.enter(identity())
        assertFailsWith<SessionFailure> { f.sessions.devices() }
        assertNull(f.vault.record); assertNull(f.sessions.currentUser.value)
        f.sessions.forget(); f.sessions.close()
    }
}
