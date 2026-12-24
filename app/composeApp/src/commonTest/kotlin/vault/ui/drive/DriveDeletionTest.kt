package vault.ui.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vault.drive.DriveExport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DriveDeletionTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private fun <T : Any> resultOf(work: suspend () -> T): T {
        var result: T? = null
        scope.launch { result = work() }
        return result!!
    }

    @Test
    fun deletingOnThePhoneStopsWhatWasNotSent() {
        val drive = FakeDriveExport(connected = true)
        resultOf { drive.inspectionDeleted("insp") }
        resultOf { drive.reportDeleted("insp", "rep") }
        assertEquals(listOf("forget insp", "cancel rep"), drive.calls)
        assertTrue(resultOf { drive.holdsCopyOf("insp") })
    }

    @Test
    fun theDriveNeverStopsALocalDeletion() {
        val drive = FakeDriveExport(connected = true, broken = true)
        resultOf { drive.inspectionDeleted("insp") }
        resultOf { drive.reportDeleted("insp", "rep") }
        assertFalse(resultOf { drive.holdsCopyOf("insp") })
        assertFalse(resultOf { drive.leaveBeforeErasing() })
        assertEquals(4, drive.calls.size)
    }

    @Test
    fun withoutTheFeatureNothingIsAsked() {
        val none: DriveExport? = null
        resultOf { none.inspectionDeleted("insp") }
        assertFalse(resultOf { none.holdsCopyOf("insp") })
        assertTrue(resultOf { none.leaveBeforeErasing() })
    }

    @Test
    fun erasingSaysWhenGoogleWasNotTold() {
        assertTrue(resultOf { FakeDriveExport(connected = true).leaveBeforeErasing() })
        assertFalse(resultOf { FakeDriveExport(connected = true).apply { told = false }.leaveBeforeErasing() })
        // Never connected: there is no permission to give back.
        assertTrue(resultOf { FakeDriveExport().apply { told = false }.leaveBeforeErasing() })
    }

    @Test
    fun cancellingIsNotAFailureToHide() {
        var reachedTheEnd = false
        val drive = object : DriveExport by FakeDriveExport() {
            override suspend fun forget(inspectionId: String): Unit = throw CancellationException("gone")
        }
        scope.launch {
            drive.inspectionDeleted("insp")
            reachedTheEnd = true
        }
        assertFalse(reachedTheEnd)
    }
}
