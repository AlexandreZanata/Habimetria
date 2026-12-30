package vault.drive

// Permission to write in the user's Google Drive, granted by the platform.
// Only the scope of files created by this app is ever requested.
const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

interface DriveAccess {
    // May open Google's own screens. Call only from a tap.
    suspend fun connect(): DriveGrant

    // Never opens a screen, so it is safe with the app closed. `account` is
    // the one wanted, when known. The phone may still answer for another.
    suspend fun token(account: String?): DriveGrant

    // Drops a token Google refused, so the next one is new.
    suspend fun discard(token: String)

    // Gives the permission back. False when Google could not be told now.
    suspend fun revoke(account: String?, permissionId: String? = null): Boolean
}

sealed interface DriveGrant {
    // Kept in memory only and never logged.
    class Granted internal constructor(
        val token: String,
        // A provisional credential belongs to this answer only. Activate it
        // around the queue write once the caller has confirmed the identity.
        internal val activate: suspend (String, suspend () -> Unit) -> Unit,
    ) : DriveGrant {
        constructor(token: String) : this(token, { _, persist -> persist() })
        override fun toString() = "Granted"
    }

    // The permission does not exist or was removed: the user must connect.
    data object NeedsUser : DriveGrant

    // The user closed or refused Google's screen.
    data object Refused : DriveGrant

    // Google does not recognize this app build. Not something users solve.
    data object NotEnabled : DriveGrant

    // Passing problem, such as no signal.
    data object Unreachable : DriveGrant
}

// Asks the system to call `DriveExport.run` when there is a network that
// fits, also with the app closed. Asking again replaces the earlier request.
interface DriveSchedule {
    fun request(wifiOnly: Boolean)
    fun cancel()
}
