package vault.ui.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import vault.account.SessionFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// What the full erase of the phone does to the account.
@OptIn(ExperimentalCoroutinesApi::class)
class AccountTracesTest {
    private val service = FakeAccountService()
    private var phonesForgotten = 0
    private var choicesForgotten = 0
    private val traces = AccountTraces(service.vault, { phonesForgotten++ }, { choicesForgotten++ })

    // The fake server answers from another thread, so the limit of ten seconds
    // counts real time here.
    private fun inside(test: suspend () -> Unit) = runTest {
        service.vault.record = service.saved()
        withContext(Dispatchers.Default) { test() }
    }

    private fun assertForgotten() {
        assertNull(service.vault.record)
        assertEquals(1 to 1, phonesForgotten to choicesForgotten)
    }

    @Test
    fun theServerIsToldAndThePhoneForgets() = inside {
        assertTrue(traces.hasSession())
        val left = traces.leave(service.sessions)
        assertTrue(left.serverTold && left.forgotten)
        assertEquals("DELETE /api/v1/account/sessions/$THIS_PHONE", service.asked.last())
        assertForgotten()
        assertFalse(traces.hasSession())
    }

    @Test
    fun withoutNetworkThePhoneForgetsAllTheSame() = inside {
        service.online = false
        val left = traces.leave(service.sessions)
        assertFalse(left.serverTold)
        assertTrue(left.forgotten)
        assertForgotten()
    }

    @Test
    fun aSilentServerHoldsTheEraseForTenSeconds() = runTest {
        service.vault.record = service.saved()
        service.silent = true
        val left = traces.leave(service.sessions)
        assertEquals(10_000, currentTime)
        assertFalse(left.serverTold)
        assertForgotten()
    }

    // Entered once, more than 30 days ago: nobody is left to be told.
    @Test
    fun aSessionThatAlreadyEndedLeavesNoWarning() = inside {
        service.sessionLives = false
        assertTrue(traces.leave(service.sessions).serverTold)
        assertForgotten()
    }

    @Test
    fun beforeErasingThePersonKnowsWhatHappensToTheAccount() = runTest {
        val pages = AccountPages(SERVICE)
        assertNull(traces.warning(pages))
        service.vault.record = service.saved()
        assertEquals(DeletionStrings.eraseKeepsAccount(pages.deletion), traces.warning(pages))
        service.vault.record = service.saved().copy(deletionAsked = true)
        assertEquals(DeletionStrings.eraseForgetsRequest(pages.deletion), traces.warning(pages))
        service.vault.failure = "storage_unavailable"
        assertEquals(DeletionStrings.eraseKeepsAccount(pages.deletion), traces.warning(pages))
    }

    // An update may bring a build that no longer knows the service.
    @Test
    fun aBuildWithoutTheAccountForgetsWhatAnEarlierOneSaved() = inside {
        val left = traces.leave(null)
        assertFalse(left.serverTold)
        assertTrue(left.forgotten)
        assertForgotten()
    }

    @Test
    fun whoNeverEnteredHasNobodyToTell() = runTest {
        assertFalse(traces.hasSession())
        val left = traces.leave(service.sessions)
        assertTrue(left.serverTold && left.forgotten)
        assertEquals(emptyList(), service.asked)
        assertForgotten()
    }

    @Test
    fun anAccessThatDoesNotOpenIsForgottenToo() = inside {
        service.vault.failure = "storage_unavailable"
        assertTrue(traces.hasSession())
        val left = traces.leave(service.sessions)
        assertFalse(left.serverTold)
        assertTrue(left.forgotten)
        assertForgotten()
    }

    @Test
    fun whatResistsIsNotCalledForgottenAndTheRestStillGoes() = inside {
        service.vault.failure = "storage_unavailable"
        service.vault.erasable = false
        assertFalse(traces.leave(service.sessions).forgotten)
        assertEquals(1 to 1, phonesForgotten to choicesForgotten)
        val stuck = AccountTraces(FakeAccountService().vault, { throw SessionFailure("storage_unavailable") }, { })
        assertFalse(stuck.leave(null).forgotten)
    }
}
