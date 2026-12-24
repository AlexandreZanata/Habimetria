package vault.account

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import kotlin.time.Duration.Companion.days

class AccountDeletionTest {
    private val lost: MockRequestHandleScope.() -> HttpResponseData = { throw IllegalStateException("sensitive transport detail") }
    private val gone: MockRequestHandleScope.() -> HttpResponseData = { refuse(HttpStatusCode.Unauthorized, "authentication_required") }

    /** A server with one account; each test changes what its routes answer. */
    private inner class Server {
        var deletion: MockRequestHandleScope.() -> HttpResponseData = { respond("", HttpStatusCode.NoContent) }
        var refresh: MockRequestHandleScope.() -> HttpResponseData = { respondPair(1) }
        var profile: MockRequestHandleScope.() -> HttpResponseData =
            { respond("""{"id":"$USER","email":"user@example.test","name":"Example"}""") }
        var deletions = 0
        val f: SessionFixture = SessionFixture { request ->
            val path = request.url.encodedPath
            when {
                request.method == HttpMethod.Delete -> {
                    assertEquals("/api/v1/account", path)
                    assertEquals(true, marked()); deletions++; deletion()
                }
                path.endsWith("/profile") -> profile()
                path.endsWith("/refresh") -> refresh()
                else -> respondPair()
            }
        }
        fun marked() = f.vault.record?.deletionAsked
        suspend fun code(ask: suspend AccountSessions.() -> Unit) = assertFailsWith<SessionFailure> { f.sessions.ask() }.code
        fun forgotten() { assertNull(f.vault.record); assertNull(f.sessions.currentUser.value); assertNull(f.sessions.currentSession.value) }
    }

    @Test fun theRecordIsMarkedBeforeAskingAndErasedAfterTheAnswer() = runTest {
        val s = Server()
        s.f.sessions.enter(identity())
        s.f.sessions.deleteAccount()
        assertEquals(1, s.deletions); s.forgotten()
        s.f.sessions.close()
    }

    @Test fun aRefusalClearsTheMarkAndTheSessionGoesOn() = runTest {
        for ((status, server) in listOf(HttpStatusCode.Conflict to "hosted_data", HttpStatusCode.TooManyRequests to "too_many_attempts")) {
            val s = Server()
            s.f.sessions.enter(identity())
            s.deletion = { refuse(status, server) }
            assertEquals(server, s.code { deleteAccount() })
            assertEquals(pair().stored(ORIGIN, DEVICE), s.f.vault.record)
            assertEquals(USER, s.f.sessions.profile().id)
            s.f.sessions.close()
        }
    }

    @Test fun aLostAnswerThatDeletedIsToldAsDeletedAndNeverAsEnterAgain() = runTest {
        for (answer in listOf(lost, { refuse(HttpStatusCode.ServiceUnavailable, "verification_unavailable") })) {
            // The access of the memory, then the saved session after a restart.
            for (restarted in listOf(false, true)) {
                val s = Server()
                s.f.sessions.enter(identity())
                s.deletion = answer
                assertEquals("deletion_unknown", s.code { deleteAccount() })
                assertEquals(true, s.marked())
                if (restarted) s.f.sessions.clearMemory()
                s.profile = gone; s.refresh = gone
                assertEquals("account_deleted", s.code { profile() })
                s.forgotten()
                s.f.sessions.close()
            }
        }
    }

    @Test fun aLostAnswerThatDidNotDeleteGivesTheAccountBack() = runTest {
        for (restarted in listOf(false, true)) {
            val s = Server()
            s.f.sessions.enter(identity())
            s.deletion = lost
            assertEquals("deletion_unknown", s.code { deleteAccount() })
            if (restarted) s.f.sessions.clearMemory()
            assertEquals(USER, s.f.sessions.profile().id)
            assertEquals(false, s.marked())
            // Ended later from another phone: the account still exists.
            s.profile = gone
            assertEquals("authentication_required", s.code { profile() })
            s.f.sessions.close()
        }
    }

    @Test fun withoutAnAnswerTheDeletionStaysUnknownAndTheMarkStays() = runTest {
        val s = Server()
        val asked = pair().stored(ORIGIN, DEVICE).copy(deletionAsked = true)
        s.f.vault.record = asked
        val answer = s.f.ping
        s.f.ping = lost
        assertEquals("deletion_unknown", s.code { profile() })
        assertEquals(asked, s.f.vault.record)
        s.f.now += 20.days
        assertEquals("deletion_unknown", s.code { profile() })
        s.f.now -= 20.days; s.f.ping = answer
        s.refresh = { refuse(HttpStatusCode.TooManyRequests, "too_many_attempts") }
        assertEquals("deletion_unknown", s.code { profile() })
        assertEquals(asked, s.f.vault.record)
        s.refresh = lost
        repeat(2) { assertEquals("deletion_unknown", s.code { profile() }) }
        assertEquals(true, s.marked())
        s.f.sessions.forget(); s.forgotten()
        s.f.sessions.close()
    }

    @Test fun aSessionThatEndedBeforeIsNotADeletedAccount() = runTest {
        val s = Server()
        s.f.sessions.enter(identity())
        s.profile = gone
        assertEquals("authentication_required", s.code { deleteAccount() })
        assertEquals(0, s.deletions); s.forgotten()
        s.f.sessions.close()
    }

    @Test fun aRequestThatTheTransportRepeatedIsADeletion() = runTest {
        val s = Server()
        s.f.sessions.enter(identity())
        s.deletion = gone
        assertEquals("account_deleted", s.code { deleteAccount() })
        s.forgotten()
        s.f.sessions.close()
    }

    @Test fun withoutNetworkNothingIsMarkedOrAsked() = runTest {
        val s = Server()
        val saved = pair().stored(ORIGIN, DEVICE)
        s.f.vault.record = saved
        s.f.ping = lost
        assertEquals("network_unavailable", s.code { deleteAccount() })
        assertEquals(saved, s.f.vault.record); assertEquals(0, s.deletions)
        s.f.sessions.close()
    }

    @Test fun aDeletionThatHappenedIsNotReportedAsAStorageFailure() = runTest {
        val s = Server()
        s.f.sessions.enter(identity())
        s.f.vault.failErase = true
        s.f.sessions.deleteAccount()
        assertEquals(true, s.marked())
        s.f.vault.failErase = false; s.refresh = gone
        assertEquals("account_deleted", s.code { profile() })
        s.forgotten()
        s.f.sessions.close()
    }

    @Test fun recordsOfEarlierVersionsAndMarkedOnesAreReadable() {
        val record = pair().stored(ORIGIN, DEVICE)
        val earlier = """{"origin":"$ORIGIN","deviceId":"$DEVICE","userId":"$USER","sessionId":"$FAMILY",""" +
            """"refreshToken":"${pair().refresh}","refreshExpiresAt":"$SESSION_END"}"""
        assertEquals(record, SessionEncoding.decode(earlier.encodeToByteArray()))
        // Unmarked records stay as an earlier version writes and reads them.
        assertEquals(earlier, SessionEncoding.encode(record).decodeToString())
        val marked = record.copy(deletionAsked = true)
        assertEquals(marked, SessionEncoding.decode(SessionEncoding.encode(marked)))
    }
}
