package vault.ui.account

import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountDeletionStateTest {
    @Test
    fun deletingEndsOutAndForgetsEverything() = insideTest {
        open()
        state.delete()
        settle()
        assertDeleted()
    }

    private fun AccountStage.assertDeleted() {
        assertEquals(AccountPhase.Out, state.phase)
        assertEquals(DeletionStrings.done, text())
        assertNull(service.vault.record)
        assertFalse(state.saved)
        assertEquals(1, google.forgets)
    }

    // Entering again would create the account anew, so while nothing is
    // proved the screen offers only to check.
    @Test
    fun aLostAnswerIsCheckedAndNeverAsksToEnterAgain() = insideTest {
        open()
        service.losesDeletionAnswer = true
        state.delete()
        settle()
        assertEquals(AccountPhase.DeletionUnknown, state.phase)
        assertTrue(state.saved)
        assertNull(text(), "the screen itself says it the first time")
        service.online = false
        state.check()
        settle()
        assertEquals(AccountPhase.DeletionUnknown, state.phase)
        assertEquals(DeletionStrings.stillUnknown, text())
        service.online = true
        state.check()
        settle()
        assertDeleted()
    }

    @Test
    fun theDoubtSurvivesAnotherStartOfTheApp() = insideTest {
        service.vault.record = service.saved().copy(deletionAsked = true)
        service.online = false
        open()
        assertEquals(AccountPhase.DeletionUnknown, state.phase)
        assertEquals(0, google.asks)
    }

    // The request never arrived: the account still answers.
    @Test
    fun anAccountThatStillAnswersWasNotDeleted() = insideTest {
        service.vault.record = service.saved().copy(deletionAsked = true)
        service.online = false
        open()
        service.online = true
        state.check()
        settle()
        assertNotNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertEquals(DeletionStrings.notDone, text())
        assertEquals(false, service.vault.record?.deletionAsked)
    }

    @Test
    fun anAccountWithHostedDataIsNotHalfDeleted() = insideTest {
        open()
        service.deletionRefusal = HttpStatusCode.Conflict to "hosted_data"
        state.delete()
        settle()
        assertIs<AccountPhase.In>(state.phase)
        assertEquals(DeletionStrings.hostedData("$SERVICE/excluir-conta/"), text())
        assertNotNull(service.vault.record)
    }

    // A check cannot prove anything when the session was lost on the way.
    @Test
    fun theSavedAccessCanBeErasedWhenNoCheckHelps() = insideTest {
        service.vault.record = service.saved().copy(deletionAsked = true, refreshToken = null)
        open()
        state.check()
        settle()
        assertEquals(AccountPhase.DeletionUnknown, state.phase)
        state.forgetSaved()
        settle()
        assertEquals(AccountPhase.Out, state.phase)
        assertNull(service.vault.record)
    }
}
