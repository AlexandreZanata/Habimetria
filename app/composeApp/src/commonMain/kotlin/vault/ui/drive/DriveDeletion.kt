package vault.ui.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import vault.drive.DriveExport

// Long enough for a slow connection, short enough for somebody who is
// waiting for the phone to be erased.
private const val LEAVE_MS = 15_000L

// What deleting on the phone does to the queue. The Drive is never a reason
// to keep something the user asked to delete, so its problems end here.

internal suspend fun DriveExport?.holdsCopyOf(inspectionId: String): Boolean =
    this != null && attempt { hasCopy(inspectionId) } == true

internal suspend fun DriveExport?.inspectionDeleted(inspectionId: String) {
    if (this != null) attempt { forget(inspectionId) }
}

internal suspend fun DriveExport?.reportDeleted(inspectionId: String, reportId: String) {
    if (this != null) attempt { cancel(inspectionId, reportId) }
}

// False when Google still thinks the app is allowed.
internal suspend fun DriveExport.leave(): Boolean = attempt { disconnect() } == true

internal suspend fun DriveExport?.leaveBeforeErasing(): Boolean {
    if (this == null) return true
    val linked = settings.value.connected
    val told = withTimeoutOrNull(LEAVE_MS) { leave() } == true
    return !linked || told
}

private suspend fun <T : Any> attempt(work: suspend () -> T): T? = try {
    work()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
