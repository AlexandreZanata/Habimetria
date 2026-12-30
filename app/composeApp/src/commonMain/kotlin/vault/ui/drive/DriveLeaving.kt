package vault.ui.drive

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import vault.drive.DriveConnection
import vault.drive.DriveExport

internal enum class DriveLeave { TELLING_GOOGLE, TOLD, NOT_TOLD }

// Disconnecting takes effect on the phone at once, but telling Google may
// take seconds. That belongs to the process: a rotation must not lose how
// it ended, because the user may have to remove the access by hand. Used
// from the main thread.
internal object DriveLeaving {
    private val last = MutableStateFlow<DriveLeave?>(null)
    val state: StateFlow<DriveLeave?> = last.asStateFlow()

    // `scope` outlives the screens. A second tap does not leave twice.
    fun start(scope: CoroutineScope, drive: DriveExport) {
        if (last.value == DriveLeave.TELLING_GOOGLE) return
        last.value = DriveLeave.TELLING_GOOGLE
        scope.launch {
            DriveRequests.stop()
            last.value = if (drive.leave()) DriveLeave.TOLD else DriveLeave.NOT_TOLD
        }
    }

    // Google would take the new permission back together with the old one,
    // so connecting waits until it knows about the old one.
    suspend fun connectAfter(drive: DriveExport): DriveConnection {
        last.first { it != DriveLeave.TELLING_GOOGLE }
        forget()
        return drive.connect()
    }

    // The end was shown, or no longer matters.
    fun forget() {
        last.value = null
    }
}
