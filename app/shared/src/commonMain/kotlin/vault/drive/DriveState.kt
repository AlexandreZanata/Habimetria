package vault.drive

import kotlinx.serialization.Serializable

// Everything the app remembers about the user's Drive. Folders and files
// are IDs only: names, streets and digests come from the frozen Manifest
// each time. A token or an upload address never gets here.
@Serializable
internal data class DriveState(
    val connected: Boolean = false,
    val account: String? = null,
    val permissionId: String? = null,
    // Google stopped a sending because the permission no longer works.
    val lostPermission: Boolean = false,
    val wifiOnly: Boolean = false,
    val lastContents: DriveContents = DriveContents.PDF,
    // By the keys of DriveKeys.kt.
    val folders: Map<String, DriveFolder> = emptyMap(),
    val reports: List<DriveReport> = emptyList(),
)

internal data class DriveUser(val permissionId: String, val email: String?)

// Older installations stored only the e-mail. An unidentified queue cannot
// be assigned to whoever happens to return the first silent token.
internal fun DriveState.belongsTo(user: DriveUser): Boolean =
    if (permissionId != null) permissionId == user.permissionId
    else account != null && account.equals(user.email, ignoreCase = true)

// `id` is stored before Google is asked to create the folder.
@Serializable
internal data class DriveFolder(
    val id: String,
    val created: Boolean = false,
    val link: String? = null,
    val files: Map<String, DriveFile> = emptyMap(),
)

// `confirmed` is the ticket of the last tap for which Google answered with
// the digest the phone has. Null until that happens for the first time.
@Serializable
internal data class DriveFile(val id: String, val confirmed: String? = null)

// `saved` is what Google confirmed, `pending` what the user asked for since.
@Serializable
internal data class DriveReport(
    val inspectionId: String,
    val reportId: String,
    val saved: DriveSaved? = null,
    val pending: DrivePending? = null,
)

@Serializable
internal data class DriveSaved(val contents: DriveContents, val at: String)

// Each tap has its own `ticket`: a run that works for an older one stops
// and can no longer change anything. A `problem` waits for the user.
@Serializable
internal data class DrivePending(
    val ticket: String,
    val contents: DriveContents,
    val problem: DriveProblem? = null,
    // A later reconnect to the new account cannot authorize earlier taps.
    val needsConfirmation: Boolean = false,
)

internal val DriveReport.waiting: Boolean get() = pending != null && pending.problem == null

internal val DriveState.anyWaiting: Boolean get() = reports.any { it.waiting }

internal fun DriveState.isWaiting(ticket: String): Boolean = reports.any { it.waiting && it.pending?.ticket == ticket }

internal fun DriveState.report(inspectionId: String, reportId: String): DriveReport? =
    reports.firstOrNull { it.inspectionId == inspectionId && it.reportId == reportId }
