package vault.ui.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import vault.local.LocalStoreException
import vault.ui.account.AccountTraces
import vault.ui.account.FakeAccountService
import vault.ui.drive.FakeDriveExport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EraseTellingTest {
    private val service = FakeAccountService().apply { vault.record = saved() }
    private val steps = mutableListOf<String>()
    private val traces = AccountTraces(service.vault, { steps += "phone" }, { steps += "google" })

    // Once the files are gone the app no longer knows whom to tell.
    @Test
    fun everybodyIsToldBeforeTheFilesGo() = runTest {
        val drive = FakeDriveExport(connected = true)
        // The fake server answers from another thread, in real time.
        val erased = withContext(Dispatchers.Default) {
            eraseTelling(drive, traces, service.sessions) {
                assertFalse(drive.settings.value.connected)
                assertNull(service.vault.record)
                steps += "files"
            }
        }
        assertEquals(Erased(googleTold = true, serverTold = true, complete = true), erased)
        assertEquals(listOf("phone", "google", "files"), steps)
    }

    @Test
    fun anAccountThatResistsLeavesTheEraseIncompleteAndTheFilesGo() = runTest {
        service.vault.erasable = false
        val erased = eraseTelling(null, traces, service.sessions) { steps += "files" }
        assertFalse(erased.complete)
        assertTrue("files" in steps)
    }

    @Test
    fun filesThatResistLeaveTheEraseIncomplete() = runTest {
        assertFalse(eraseTelling(null, null, null) { throw LocalStoreException("1 item") }.complete)
        // The rows are still there: saying that they were erased would be false.
        assertFailsWith<IllegalArgumentException> { eraseTelling(null, null, null) { throw IllegalArgumentException("disk") } }
    }

    // Ten seconds are not enough to read what is left to do, and the phone
    // no longer knows it.
    @Test
    fun whatIsLeftToDoWaitsOnTheStartScreen() {
        fun place(google: Boolean, server: Boolean, complete: Boolean): String {
            var place = ""
            Erased(google, server, complete).tell({ place += "here" }, { place += "start" }, { place += "passing" })
            return place
        }
        assertEquals("passing", place(google = true, server = true, complete = true))
        assertEquals(listOf("start", "start"), listOf(place(false, true, true), place(true, false, true)))
        assertEquals("here", place(google = false, server = false, complete = false))
    }

    @Test
    fun oneMessageTellsWhoDoesNotKnow() {
        val texts = listOf(true, false).flatMap { google -> listOf(true, false).map { server -> google to server } }
            .associateWith { (google, server) -> erasedText(Erased(google, server, complete = true)) }
        assertEquals("Todos os dados foram apagados deste celular.", texts[true to true])
        texts.forEach { (told, text) ->
            assertEquals(!told.first, "avisar o Google" in text, text)
            assertEquals(!told.second, "avisar o servidor da Conta do Habimetria" in text, text)
        }
        val incomplete = erasedText(Erased(googleTold = false, serverTold = false, complete = false))
        assertTrue(incomplete.startsWith(PrivacyStrings.incomplete) && "avisar o Google" in incomplete && "avisar o servidor" in incomplete)
    }
}
