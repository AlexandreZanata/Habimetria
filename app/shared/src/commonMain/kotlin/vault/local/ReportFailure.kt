package vault.local

import kotlinx.coroutines.CancellationException

// Why a Report was not produced. The interface needs to know what trying
// again can solve: never SIGNING_KEY_LOST, PHOTO_MISSING or REPORT_ALTERED.
enum class ReportFailure {
    SIGNING_KEY_LOST, NO_SPACE, OUT_OF_MEMORY, PHOTO_MISSING, REPORT_ALTERED, CANCELLED, OTHER
}

// This installation no longer holds the key that sealed the Inspection.
class SigningKeyLostException : IllegalArgumentException("sealing key unavailable for new issuance")

// The finished Report on disk differs from its receipt. It is never
// replaced; only a new version can be generated.
class AlteredReportException : IllegalArgumentException("existing finalized report was modified; cannot overwrite")

class NotEnoughSpaceException(val needed: Long, val available: Long) :
    IllegalStateException("not enough free space: $available of $needed bytes")

// Carries an Error out as an Exception, so callers that handle failures
// handle this one too.
class RenderingErrorException(cause: Throwable) : IllegalStateException("rendering stopped: ${cause.message}", cause)

fun reportFailureOf(cause: Throwable): ReportFailure = when {
    cause is SigningKeyLostException -> ReportFailure.SIGNING_KEY_LOST
    cause is AlteredReportException -> ReportFailure.REPORT_ALTERED
    cause is IncompleteReportException -> ReportFailure.PHOTO_MISSING
    cause is CancellationException || cause is RenderCancelledException -> ReportFailure.CANCELLED
    cause is NotEnoughSpaceException || cause.saysDiskFull() -> ReportFailure.NO_SPACE
    cause.isOutOfMemory() || cause.cause?.isOutOfMemory() == true -> ReportFailure.OUT_OF_MEMORY
    else -> ReportFailure.OTHER
}

// The space probe is optional, so the write itself may be what finds out.
private val DISK_FULL_MESSAGES = listOf("ENOSPC", "No space left on device", "database or disk is full")

private fun Throwable.saysDiskFull(): Boolean = DISK_FULL_MESSAGES.any { message.orEmpty().contains(it, ignoreCase = true) }

// Common code has no OutOfMemoryError type; every platform uses this name.
private fun Throwable.isOutOfMemory(): Boolean = this::class.simpleName == "OutOfMemoryError"
