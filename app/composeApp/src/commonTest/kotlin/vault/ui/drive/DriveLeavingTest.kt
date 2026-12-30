package vault.ui.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vault.drive.DriveConnection
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class DriveLeavingTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val state get() = DriveLeaving.state.value

    @AfterTest
    fun forget() = DriveLeaving.forget()

    @Test
    fun howItEndedWaitsForAScreenRecreatedMeanwhile() {
        val drive = FakeDriveExport(connected = true).apply { told = false; telling = CompletableDeferred() }
        DriveLeaving.start(scope, drive)
        assertFalse(drive.settings.value.connected)
        assertEquals(DriveLeave.TELLING_GOOGLE, state)
        DriveLeaving.start(scope, drive)
        assertEquals(listOf("disconnect"), drive.calls)
        drive.telling?.complete(Unit)
        assertEquals(DriveLeave.NOT_TOLD, state)
    }

    // Google would take back the new permission with the old one.
    @Test
    fun aNewConnectionWaitsUntilGoogleKnowsAboutTheOldOne() {
        val drive = FakeDriveExport(connected = true).apply { telling = CompletableDeferred() }
        DriveLeaving.start(scope, drive)
        var answer: DriveConnection? = null
        scope.launch { answer = DriveLeaving.connectAfter(drive) }
        assertEquals(listOf("disconnect"), drive.calls)
        drive.telling?.complete(Unit)
        assertEquals(listOf("disconnect", "connect"), drive.calls)
        // What was said about the old connection is not said about this one.
        assertNull(state)
        drive.google.complete(DriveConnection.CONNECTED)
        assertEquals(DriveConnection.CONNECTED, answer)
    }

    @Test
    fun aFailureMeansGoogleWasNotTold() {
        DriveLeaving.start(scope, FakeDriveExport(connected = true, broken = true))
        assertEquals(DriveLeave.NOT_TOLD, state)
        DriveLeaving.start(scope, FakeDriveExport(connected = true))
        assertEquals(DriveLeave.TOLD, state)
    }

    @Test
    fun disconnectingCancelsAnOpenReconnection() {
        val drive = FakeDriveExport(connected = true)
        DriveRequests.start(scope, "reconnect") { DriveLeaving.connectAfter(drive) }
        DriveLeaving.start(scope, drive)
        drive.google.complete(DriveConnection.CONNECTED)
        assertEquals(DriveLeave.TOLD, state)
        assertNull(DriveRequests.state.value)
        assertFalse(drive.settings.value.connected)
    }
}
