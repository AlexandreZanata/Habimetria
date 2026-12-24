package vault.account

import kotlinx.coroutines.test.runTest
import kotlin.test.*

/** The person locks the phone while the answer to a renewal is on its way: the secret is spent. */
class LockedPhoneTest {
    private fun DeletionServer.lockDuring(answer: Answer) { refresh = { f.vault.locked = true; answer() } }

    @Test fun theProofOfADeletionWaitsForThePhone() = runTest {
        for ((renewal, code) in listOf(gone to "account_deleted", ended to "account_not_deleted")) {
            val s = DeletionServer()
            s.f.vault.record = s.asked
            s.lockDuring(renewal)
            repeat(2) { assertEquals("storage_locked", s.code { profile() }) }
            s.f.vault.locked = false
            assertEquals(code, s.code { profile() })
            assertEquals(1, s.refreshes)
            s.forgotten()
            s.f.sessions.close()
        }
    }

    @Test fun aRenewedSessionIsNotLost() = runTest {
        for (deletionAsked in listOf(true, false)) {
            val s = DeletionServer()
            s.f.vault.record = s.asked.copy(deletionAsked = deletionAsked)
            s.lockDuring { respondPair(1) }
            assertEquals("storage_locked", s.code { profile() })
            s.f.vault.locked = false
            assertEquals(USER, s.f.sessions.profile().id)
            assertEquals(1, s.refreshes)
            assertEquals(pair(1).stored(ORIGIN, DEVICE), s.f.vault.record)
            assertEquals(deletionAsked, s.f.sessions.takeDeletionDenial())
            s.f.sessions.close()
        }
    }

    @Test fun whatWasForgottenMeanwhileDoesNotComeBack() = runTest {
        val s = DeletionServer()
        s.f.vault.record = s.asked
        s.lockDuring { respondPair(1) }
        assertEquals("storage_locked", s.code { profile() })
        s.f.vault.locked = false
        s.f.sessions.forget()
        assertEquals("authentication_required", s.code { profile() })
        s.forgotten()
        s.f.sessions.close()
    }
}
