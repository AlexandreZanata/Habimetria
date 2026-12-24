package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import kotlin.time.Duration.Companion.days

/** docs/03-architecture/account_deletion.md, "Answer to the renewal of a marked session". */
class DeletionProofTest {
    private val before = "Thu, 10 Dec 2026 12:00:00 GMT"
    private val after = "Fri, 11 Dec 2026 12:00:01 GMT"

    @Test fun eachAnswerToTheRenewalHasOneMeaning() = runTest {
        val expected = listOf(
            refusal("session_ended", null) to "account_not_deleted",
            refusal("session_ended", after) to "account_not_deleted",
            refusal("authentication_required", null) to "account_deleted",
            refusal("authentication_required", before) to "account_deleted",
            refusal("authentication_required", "yesterday") to "account_deleted",
            // The server had already forgotten the session, whatever happened.
            refusal("authentication_required", after) to "deletion_unprovable",
            refusal("surprise", before) to "deletion_unprovable",
        )
        for ((renewal, code) in expected) {
            val s = DeletionServer()
            s.f.vault.record = s.asked
            s.refresh = renewal
            assertEquals(code, s.code { profile() })
            s.forgotten()
            assertFalse(s.f.sessions.takeDeletionDenial())
            s.f.sessions.close()
        }
    }

    private fun refusal(code: String, date: String?): Answer = { refuse(HttpStatusCode.Unauthorized, code, date) }

    @Test fun aRenewalThatWorksProvesThatTheAccountExistsAndIsToldOnce() = runTest {
        val s = DeletionServer()
        s.f.vault.record = s.asked
        assertEquals(USER, s.f.sessions.profile().id)
        assertEquals(false, s.marked())
        assertTrue(s.f.sessions.takeDeletionDenial())
        assertFalse(s.f.sessions.takeDeletionDenial())
        s.f.sessions.close()
    }

    // The deletion may still be running, and the other routes do not wait for it.
    @Test fun afterALostAnswerOnlyTheRenewalIsBelieved() = runTest {
        for (answer in listOf(lost, { refuse(HttpStatusCode.ServiceUnavailable, "verification_unavailable") })) {
            for ((renewal, code) in listOf(gone to "account_deleted", ended to "account_not_deleted")) {
                val s = DeletionServer()
                s.f.sessions.enter(identity())
                s.deletion = answer
                assertEquals("deletion_unknown", s.code { deleteAccount() })
                assertEquals(true, s.marked())
                s.refresh = renewal
                s.profile = { error("the access in memory proves nothing") }
                assertEquals(code, s.code { profile() })
                s.forgotten()
                s.f.sessions.close()
            }
        }
    }

    @Test fun aLostAnswerThatDidNotDeleteGivesTheAccountBack() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.deletion = lost
        assertEquals("deletion_unknown", s.code { deleteAccount() })
        assertEquals(USER, s.f.sessions.profile().id)
        assertEquals(1, s.refreshes); assertEquals(false, s.marked())
        // Ended later from another phone: the account still exists.
        s.profile = gone; s.refresh = ended
        assertEquals("sign_in_required", s.code { profile() })
        s.f.sessions.close()
    }

    @Test fun withoutAnAnswerTheDeletionStaysUnknownAndTheMarkStays() = runTest {
        val s = DeletionServer()
        s.f.vault.record = s.asked
        val answer = s.f.ping
        s.f.ping = lost
        assertEquals("deletion_unknown", s.code { profile() })
        assertEquals(s.asked, s.f.vault.record)
        s.f.ping = answer
        s.refresh = { refuse(HttpStatusCode.TooManyRequests, "too_many_attempts") }
        assertEquals("deletion_unknown", s.code { profile() })
        assertEquals(s.asked, s.f.vault.record)
        s.refresh = lost
        repeat(2) { assertEquals("deletion_unknown", s.code { profile() }) }
        assertEquals(true, s.marked())
        s.f.sessions.forget(); s.forgotten()
        s.f.sessions.close()
    }

    // The doubt must end one day, and only the server knows which day it is.
    @Test fun pastItsTimeByThePhoneTheServerIsStillAsked() = runTest {
        val s = DeletionServer()
        s.f.vault.record = s.asked
        s.f.now += 20.days
        val answer = s.f.ping
        s.f.ping = lost
        assertEquals("deletion_unknown", s.code { profile() })
        assertEquals(s.asked, s.f.vault.record)
        s.f.ping = answer; s.refresh = gone
        assertEquals("deletion_unprovable", s.code { profile() })
        s.forgotten()
        // The clock of the phone was wrong.
        s.f.vault.record = s.asked; s.refresh = { respondPair(1) }
        assertEquals(USER, s.f.sessions.profile().id)
        s.f.sessions.close()
    }
}
