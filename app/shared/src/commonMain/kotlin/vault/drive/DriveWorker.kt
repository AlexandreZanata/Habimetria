package vault.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

// The system can grant time with or without the interface open. The host
// calls these functions on the same thread as the supplied scope. The
// export moves disk and network work off that thread.
class DriveWorker(
    private val scope: CoroutineScope,
    private val export: GoogleDriveExport?,
    private val inspected: (success: Boolean) -> Unit,
    private val finished: (retry: Boolean) -> Unit,
) {
    private var checking: Job? = null
    private var sending: Job? = null

    // A force quit may have discarded the system request. This only
    // reissues it when the persisted queue still holds work.
    fun inspectQueue(): Job = checking?.takeIf { it.isActive } ?: scope.launch {
        val success = try {
            export?.requestWaiting()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        ensureActive()
        inspected(success)
    }.also { checking = it }

    fun startSending(): Job = sending?.takeIf { it.isActive } ?: scope.launch {
        val retry = try {
            export?.run() == DriveRun.RETRY
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            true
        }
        // A revoked grant of execution time must never complete a newer run.
        ensureActive()
        finished(retry)
    }.also { sending = it }

    fun stopSending() {
        sending?.cancel()
        sending = null
    }
}
