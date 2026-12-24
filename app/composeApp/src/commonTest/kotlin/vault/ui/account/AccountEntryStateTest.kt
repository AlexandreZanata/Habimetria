package vault.ui.account

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import vault.account.GoogleAnswer
import vault.ui.components.NoticeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountEntryStateTest {
    @Test
    fun openingWithoutASessionAsksNobody() = accountTest {
        open()
        assertEquals(AccountPhase.Out, state.phase)
        assertFalse(state.saved)
        assertNull(text())
        assertEquals(0, google.asks)
        assertEquals(emptyList(), service.asked)
    }

    @Test
    fun enteringShowsThePersonAndThePhones() = accountTest {
        open()
        enter()
        val profile = assertNotNull(assertIs<AccountPhase.In>(state.phase).profile)
        assertEquals("Ana Souza" to "ana@example.com", profile.name to profile.email)
        assertEquals(listOf(THIS_PHONE, OTHER_PHONE), state.phones?.map { it.id })
        assertEquals(THIS_PHONE, state.thisPhone.value)
        assertTrue(state.saved)
        assertNull(text())
        assertNull(state.work)
    }

    // Rotating the phone opens the same visit again; leaving and coming back
    // opens another one. Neither may cancel what Google was asked.
    @Test
    fun anEntryOutlivesTheScreenAndIsAskedOnce() = accountTest {
        open()
        state.enter()
        turn()
        state.enter()
        state.open("first")
        state.open("second")
        turn()
        assertEquals(AccountWork.ASKING_GOOGLE, state.work)
        assertEquals(1, google.asks)
        google.accept()
        settle()
        assertIs<AccountPhase.In>(state.phase)
        assertEquals(1, service.asked.count { it.endsWith("/google") })
    }

    @Test
    fun googleWithoutAnIdentityReachesNoServer() = accountTest {
        open()
        val expected = mapOf(
            GoogleAnswer.Closed to EntryStrings.closed,
            GoogleAnswer.NoAccount to EntryStrings.noGoogleAccount,
            GoogleAnswer.OutdatedServices to EntryStrings.outdatedServices,
            GoogleAnswer.Interrupted to EntryStrings.interrupted,
            GoogleAnswer.Unavailable to EntryStrings.googleUnavailable,
        )
        expected.forEach { (answer, advice) ->
            google.answer = CompletableDeferred(answer)
            state.enter()
            settle()
            assertEquals(advice, text())
            assertEquals(AccountPhase.Out, state.phase)
        }
        assertEquals(emptyList(), service.asked)
        assertEquals(NoticeKind.INFO, googleNews(GoogleAnswer.Closed)?.kind, "closing the screen is not an error")
    }

    @Test
    fun aRefusedEntrySaysWhatToDo() = accountTest {
        open()
        val expected = mapOf(
            (HttpStatusCode.Unauthorized to "authentication_required") to EntryStrings.refused,
            (HttpStatusCode.Conflict to "email_in_use") to EntryStrings.emailInUse("$SERVICE/excluir-conta/"),
            (HttpStatusCode.TooManyRequests to "too_many_attempts") to AccountStrings.tooManyTries,
            (HttpStatusCode.ServiceUnavailable to "service_unavailable") to AccountStrings.serviceDown,
        )
        expected.forEach { (refusal, advice) ->
            service.refusal = refusal
            enter()
            assertEquals(advice, text())
            assertEquals(AccountPhase.Out, state.phase, "nobody entered")
            assertFalse(state.saved)
        }
        service.refusal = null
        service.online = false
        enter()
        assertEquals(EntryStrings.noNetwork, text())
        assertEquals(AccountPhase.Out, state.phase)
    }

    // What an earlier visit was told belongs to it, also after a rotation.
    @Test
    fun aMessageBelongsToTheVisitThatAsked() = accountTest {
        open()
        google.answer = CompletableDeferred(GoogleAnswer.Closed)
        state.enter()
        settle()
        open("first")
        assertEquals(EntryStrings.closed, text("first"))
        assertNull(text("second"))
        open("second")
        assertNull(text("second"))
    }

    // Without Google services nobody can enter, but who is in can leave.
    @Test
    fun aPhoneWithoutGoogleSeesTheAccountOnlyWhileASessionIsSaved() = accountTest {
        fun offered(hasGoogle: Boolean) =
            OptionalAccount(service.sessions, google, SERVICE, hasGoogle, CoroutineScope(Job()))
        assertTrue(offered(hasGoogle = true).isOffered)
        val without = offered(hasGoogle = false)
        without.state.look()
        assertFalse(without.isOffered)
        service.vault.record = service.saved()
        without.state.look()
        assertTrue(without.isOffered)
        service.vault.failure = "storage_unavailable"
        without.state.look()
        assertTrue(without.isOffered, "a session that does not open still has to be erased")
    }
}
