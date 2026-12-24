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
    fun anAccountThatStillAnswersWasNotDeleted() = stillAnswers(offlineFirst = true)

    // The app was closed meanwhile, so no screen remembers the doubt.
    @Test
    fun anotherStartOfTheAppSaysThatItWasNotDeleted() = stillAnswers(offlineFirst = false)

    private fun stillAnswers(offlineFirst: Boolean) = insideTest {
        service.vault.record = service.saved().copy(deletionAsked = true)
        service.online = !offlineFirst
        open()
        if (offlineFirst) {
            service.online = true
            state.check()
            settle()
        }
        assertNotNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertEquals(DeletionStrings.notDone, text())
        assertEquals(false, service.vault.record?.deletionAsked)
        state.reload()
        settle()
        assertNull(text(), "said once")
    }

    // The session ended somewhere else and the request never arrived: saying
    // that the account was deleted would leave the person's data there.
    @Test
    fun aSessionThatEndedIsNeverToldAsADeletion() = insideTest {
        open()
        service.losesDeletion = true
        state.delete()
        settle()
        assertEquals(AccountPhase.DeletionUnknown, state.phase)
        service.sessionLives = false
        state.check()
        settle()
        assertEquals(AccountPhase.Ended, state.phase)
        assertEquals(DeletionStrings.endedBefore, text())
        assertNull(service.vault.record)
        assertEquals(0, google.forgets)
    }

    // Nothing else remembers how it ended, so it waits for who reads it.
    @Test
    fun theEndOfADeletionWaitsForTheNextVisit() {
        for ((deleted, text) in listOf(true to DeletionStrings.done, false to DeletionStrings.endedBefore)) insideTest {
            service.vault.record = service.saved().copy(deletionAsked = true)
            if (deleted) service.exists = false else service.sessionLives = false
            open("left before the answer")
            open("next")
            assertEquals(text, text("next"))
            state.shown(assertNotNull(state.newsFor("next")))
            open("another")
            assertNull(text("another"), "read already")
            assertEquals(AccountPhase.Out, state.phase)
        }
    }

    // The doubt ends one day, without an answer.
    @Test
    fun afterTheEndOfTheSessionNobodyKnows() = insideTest {
        service.vault.record = service.saved().copy(deletionAsked = true)
        service.exists = false
        service.date = "Thu, 01 Jan 2099 00:00:01 GMT"
        open()
        assertEquals(AccountPhase.Ended, state.phase)
        assertEquals(DeletionStrings.unprovable(pages.deletion), text())
        assertFalse(state.saved)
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
