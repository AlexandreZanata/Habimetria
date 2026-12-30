package vault.drive

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Saves concluded Reports in the user's own Google Drive, one tap each.
// Rules: docs/02-product/google_drive.md. A null DriveExport in the
// interface means the feature is not offered on this phone or build.
interface DriveExport {
    val settings: StateFlow<DriveSettings>

    // The copy of one Report. Starts with what is stored, then follows it.
    fun copy(inspectionId: String, reportId: String): Flow<DriveCopy>

    suspend fun connect(): DriveConnection

    // Queues the Report and returns without waiting for the network. Asking
    // again with photos adds them to a PDF that is already there.
    suspend fun save(inspectionId: String, reportId: String, contents: DriveContents)

    // Stops what was not sent. What Google already confirmed stays there.
    suspend fun cancel(inspectionId: String, reportId: String)

    suspend fun retry(inspectionId: String, reportId: String)

    suspend fun setWifiOnly(value: Boolean)

    // Local side always ends disconnected. False when Google could not be
    // told: the user can still remove the access in the Google account.
    suspend fun disconnect(): Boolean

    // The Inspection is being deleted from the phone.
    suspend fun forget(inspectionId: String)

    // True when anything of this Inspection is in the Drive.
    suspend fun hasCopy(inspectionId: String): Boolean

    // One pass over the queue. Runs once at a time; a second call waits.
    suspend fun run(): DriveRun
}

enum class DriveContents { PDF, PDF_AND_PHOTOS }

data class DriveSettings(
    val connected: Boolean = false,
    // Null when Google does not inform it.
    val account: String? = null,
    // Connected once, but Google no longer accepts it. Known only after a
    // sending tried: nothing is asked of Google just to show a screen.
    val lostPermission: Boolean = false,
    val wifiOnly: Boolean = false,
    val lastContents: DriveContents = DriveContents.PDF,
    // Opens the `Habimetria` folder; null before the first save.
    val folderLink: String? = null,
)

enum class DriveConnection { CONNECTED, REFUSED, NOT_ENABLED, UNREACHABLE }

sealed interface DriveCopy {
    data object None : DriveCopy

    data class Waiting(val contents: DriveContents, val wifiOnly: Boolean) : DriveCopy

    // `sent` counts whole files that Google confirmed.
    data class Sending(val contents: DriveContents, val sent: Int, val total: Int) : DriveCopy

    // `savedAt` is an ISO instant of the phone's clock.
    data class Saved(val contents: DriveContents, val savedAt: String, val link: String?) : DriveCopy

    // Nothing more is tried until the user acts.
    data class Stopped(
        val contents: DriveContents,
        val problem: DriveProblem,
        // The new Google Account is connected. This Report still needs its own tap.
        val needsConfirmation: Boolean = false,
    ) : DriveCopy
}

enum class DriveProblem {
    // Permission removed or never given.
    RECONNECT,
    DRIVE_FULL,
    // The company that manages the account does not allow it.
    BLOCKED_BY_ADMIN,
    // The PDF or a photo on the phone does not match its record.
    FILE_ALTERED,
    FILE_MISSING,
    // Google refused for a reason the user cannot solve.
    REFUSED_BY_GOOGLE,
}

enum class DriveRun {
    DONE,
    // Something passing stopped it: call again later.
    RETRY,
    // What is left waits for the user.
    STOPPED,
}
