package vault.ui.account

import io.ktor.http.HttpStatusCode
import vault.ui.components.NoticeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The account of somebody who entered in an earlier start of the app.
class AccountStateTest {
    @Test
    fun aSavedSessionOpensByItself() = insideTest {
        open()
        assertEquals("ana@example.com", assertIs<AccountPhase.In>(state.phase).profile?.email)
        assertEquals(2, state.phones?.size)
        assertEquals(THIS_PHONE, state.thisPhone.value)
        assertEquals(0, google.asks)
    }

    @Test
    fun withoutNetworkThePersonStaysIn() = insideTest {
        service.online = false
        open()
        assertNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertEquals("Sem internet agora. Você continua na sua conta.", text())
        assertTrue(assertNotNull(state.newsFor("first")).offersRetry)
        assertEquals(service.saved(), service.vault.record, "the saved session is untouched")
        service.online = true
        state.reload()
        settle()
        assertNotNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertNull(text())
    }

    @Test
    fun losingTheNetworkLaterKeepsWhatIsOnTheScreen() = insideTest {
        open()
        service.online = false
        state.reload()
        settle()
        assertNotNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertEquals(AccountStrings.offline, text())
    }

    @Test
    fun aSessionEndedElsewhereSaysSo() = insideTest {
        service.exists = false
        open()
        assertEquals(AccountPhase.Ended, state.phase)
        assertFalse(state.saved)
        assertEquals(EntryStrings.endedTitle, AccountStrings.row(state.saved, state.phase))
        assertNull(text())
        service.exists = true
        enter()
        assertIs<AccountPhase.In>(state.phase)
    }

    // Found out by a list or a button, and not when the page opens.
    @Test
    fun aSessionEndedElsewhereIsNoticedByAnyRequest() = insideTest {
        open()
        service.sessionLives = false
        state.endAccess(state.phones!!.single { it.id == OTHER_PHONE })
        settle()
        assertEquals(AccountPhase.Ended, state.phase)
        assertNull(service.vault.record)
    }

    // Ended from another phone while this one showed the person as in.
    @Test
    fun leavingASessionThatAlreadyEndedWarnsAboutNothing() = insideTest {
        service.online = false
        open()
        service.online = true
        service.sessionLives = false
        state.signOut()
        settle()
        assertEquals(AccountStrings.signedOut, text())
    }

    @Test
    fun leavingForgetsHereAndTellsTheServer() = insideTest {
        open()
        state.signOut()
        settle()
        assertEquals(AccountPhase.Out, state.phase)
        assertEquals(AccountStrings.signedOut, text())
        assertNull(service.vault.record)
        assertFalse(state.saved)
        assertEquals(1, google.forgets)
        assertEquals("DELETE /api/v1/account/sessions/$THIS_PHONE", service.asked.last())
    }

    @Test
    fun leavingWithoutNetworkSaysThatTheServerDoesNotKnow() = insideTest {
        service.online = false
        open()
        state.signOut()
        settle()
        assertEquals(AccountPhase.Out, state.phase)
        assertEquals(AccountStrings.signedOutHereOnly, text())
        assertNull(service.vault.record)
        assertEquals(1, google.forgets)
    }

    @Test
    fun endingAnotherPhoneTakesItFromTheList() = insideTest {
        open()
        state.endAccess(state.phones!!.single { it.id == OTHER_PHONE })
        settle()
        assertEquals(listOf(THIS_PHONE), state.phones?.map { it.id })
        assertEquals("Acesso encerrado em Samsung SM-A155M.", text())
        assertIs<AccountPhase.In>(state.phase)
    }

    @Test
    fun aServiceThatFailsDoesNotTakeThePersonOut() = insideTest {
        open()
        service.refusal = HttpStatusCode.TooManyRequests to "too_many_attempts"
        state.reload()
        settle()
        assertIs<AccountPhase.In>(state.phase)
        assertEquals(AccountStrings.tooManyTries, text())
    }

    // Saved credentials that cannot be used must never close the screen: the
    // user can always erase them and enter again.
    @Test
    fun anUnreadableAccessCanBeErased() = insideTest {
        service.vault.failure = "storage_unavailable"
        erasingOpensTheScreen(AccountStrings.unreadable)
    }

    @Test
    fun theAccessOfAnotherServiceCanBeErased() = insideTest {
        service.vault.record = service.saved().copy(origin = "https://other.example")
        erasingOpensTheScreen(AccountStrings.otherService)
    }

    private suspend fun AccountStage.erasingOpensTheScreen(reason: String) {
        open()
        assertEquals(AccountPhase.Unreadable, state.phase)
        assertEquals(reason, text())
        assertTrue(state.saved)
        state.forgetSaved()
        settle()
        assertEquals(AccountPhase.Out, state.phase)
        assertEquals(AccountStrings.forgotten, text())
        assertFalse(state.saved)
        assertEquals(1, google.forgets)
    }

    @Test
    fun aLockedPhoneWaits() = insideTest {
        service.vault.failure = "storage_locked"
        open()
        assertEquals(AccountPhase.Opening, state.phase)
        assertEquals(AccountStrings.phoneLocked to NoticeKind.WARNING, state.newsFor("first")?.let { it.text to it.kind })
        service.vault.failure = null
        state.reload()
        settle()
        assertIs<AccountPhase.In>(state.phase)
    }

    // The full erase stops what runs, so nothing of it comes back later.
    @Test
    fun afterTheFullEraseNothingIsRemembered() = insideTest {
        open()
        service.silent = true
        state.reload()
        turn()
        state.stop()
        state.reset()
        assertNull(state.work)
        assertNull(state.phones)
        assertEquals(AccountPhase.Opening, state.phase)
        assertFalse(state.saved)
        assertNull(text())
    }

    @Test
    fun theRowSaysWhoIsIn() {
        assertEquals("Opcional. Só identifica você, não guarda vistorias.", AccountStrings.row(saved = false, AccountPhase.Opening))
        assertEquals("Você entrou neste celular.", AccountStrings.row(saved = true, AccountPhase.Opening))
        assertEquals("Não deu para confirmar a exclusão.", AccountStrings.row(saved = true, AccountPhase.DeletionUnknown))
    }
}
