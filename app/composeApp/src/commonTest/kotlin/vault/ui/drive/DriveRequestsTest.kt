package vault.ui.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.drive.DriveConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DriveRequestsTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val state get() = DriveRequests.state.value

    @Test
    fun theAnswerWaitsForAScreenRecreatedMeanwhile() {
        val drive = FakeDriveExport()
        DriveRequests.start(scope, "rotated", drive::connect)
        assertEquals(DriveRequest("rotated"), state)
        // The screen came back and the button was tapped again.
        DriveRequests.start(scope, "rotated", drive::connect)
        assertEquals(listOf("connect"), drive.calls)
        drive.google.complete(DriveConnection.CONNECTED)
        assertEquals(DriveRequest("rotated", DriveConnection.CONNECTED), state)
        assertTrue(drive.settings.value.connected)
    }

    @Test
    fun aRefusalCanBeAskedAgain() {
        val drive = FakeDriveExport()
        DriveRequests.start(scope, "refused", drive::connect)
        drive.google.complete(DriveConnection.REFUSED)
        assertEquals(DriveConnection.REFUSED, state?.answer)
        drive.google = CompletableDeferred()
        DriveRequests.start(scope, "refused", drive::connect)
        assertNull(state?.answer)
        assertEquals(2, drive.calls.size)
    }

    @Test
    fun aFailureIsAnAnswerToo() {
        DriveRequests.start(scope, "failed", FakeDriveExport(broken = true)::connect)
        assertEquals(DriveConnection.UNREACHABLE, state?.answer)
    }

    @Test
    fun closingTheSheetForgetsOnlyItsOwnRequest() {
        val drive = FakeDriveExport()
        DriveRequests.start(scope, "closed", drive::connect)
        DriveRequests.drop("another")
        assertEquals("closed", state?.asker)
        DriveRequests.drop("closed")
        assertNull(state)
        drive.google.complete(DriveConnection.REFUSED)
        assertNull(state)
    }

    @Test
    fun aNewScreenReplacesAnAbandonedRequest() {
        val abandoned = FakeDriveExport()
        DriveRequests.start(scope, "old", abandoned::connect)
        val drive = FakeDriveExport()
        DriveRequests.start(scope, "new", drive::connect)
        abandoned.google.complete(DriveConnection.REFUSED)
        assertEquals(DriveRequest("new"), state)
        drive.google.complete(DriveConnection.CONNECTED)
        assertEquals(DriveRequest("new", DriveConnection.CONNECTED), state)
    }

    @Test
    fun everyAnswerHasOneWayForward() {
        assertEquals(ConnectAdvice(null, ConnectAction.CONNECT), connectAdvice(null))
        assertEquals(ConnectAction.CONNECT, connectAdvice(DriveConnection.REFUSED).action)
        assertEquals(ConnectAction.TRY_AGAIN, connectAdvice(DriveConnection.UNREACHABLE).action)
        val notEnabled = connectAdvice(DriveConnection.NOT_ENABLED)
        // Asking again cannot help here; sharing the PDF does.
        assertEquals(ConnectAction.WITHOUT_DRIVE, notEnabled.action)
        assertTrue("ainda não está habilitada para o Google Drive" in notEnabled.text!! && "Compartilhar o PDF" in notEnabled.text)
    }

    @Test
    fun erasingWaitsForEveryConsentAndBlocksNewOnes() {
        val finishing = CompletableDeferred<Unit>()
        val drive = FakeDriveExport()
        DriveRequests.start(scope, "superseded") {
            try { awaitCancellation() } finally { withContext(NonCancellable) { finishing.await() } }
        }
        DriveRequests.start(scope, "latest", drive::connect)
        val erase = scope.launch {
            DriveRequests.whileErasing {
                DriveRequests.start(scope, "during", drive::connect)
                drive.disconnect()
            }
        }
        assertEquals(listOf("connect"), drive.calls)
        finishing.complete(Unit)
        drive.google.complete(DriveConnection.CONNECTED)
        assertTrue(erase.isCompleted)
        assertEquals(listOf("connect", "disconnect"), drive.calls)
        assertNull(state)
        assertEquals(false, drive.settings.value.connected)
    }
}
