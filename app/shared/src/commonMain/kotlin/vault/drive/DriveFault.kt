package vault.drive

// What an unsuccessful request to Drive means for the sending.
internal enum class DriveFault {
    STORAGE_FULL,
    RATE_LIMIT,
    DOMAIN_POLICY,
    MISSING_SCOPE,
    // Gone, or no longer within reach of this app. Google does not say which.
    NOT_FOUND,
    ID_IN_USE,
    UNAUTHORIZED,
    // The phone answered with a permission of somebody else.
    OTHER_ACCOUNT,
    // No signal, a busy service, an answer cut in half.
    PASSING,
    REFUSED,
}

// Carries no address, token or name: it may end up in a crash report.
internal class DriveException(val fault: DriveFault) : Exception("Google Drive: $fault")

internal val DriveFault.passes: Boolean get() = this == DriveFault.PASSING || this == DriveFault.RATE_LIMIT

// Null for what passes by itself.
internal fun DriveFault.problem(): DriveProblem? = when (this) {
    DriveFault.PASSING, DriveFault.RATE_LIMIT -> null
    DriveFault.UNAUTHORIZED, DriveFault.OTHER_ACCOUNT, DriveFault.MISSING_SCOPE -> DriveProblem.RECONNECT
    DriveFault.STORAGE_FULL -> DriveProblem.DRIVE_FULL
    DriveFault.DOMAIN_POLICY -> DriveProblem.BLOCKED_BY_ADMIN
    DriveFault.NOT_FOUND, DriveFault.ID_IN_USE, DriveFault.REFUSED -> DriveProblem.REFUSED_BY_GOOGLE
}
