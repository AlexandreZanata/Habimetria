package vault.drive

import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

// Implemented by the Swift host. Every callback runs on the main thread.
interface IosDriveScheduler {
    fun attach(worker: IosDriveJobs)
    fun request(wifiOnly: Boolean)
    fun cancel()
    fun inspected(success: Boolean)
    fun finished(retry: Boolean)
}

// One process-wide worker for both foreground and background launches.
// Only the shared Drive queue decides what may be sent and what is saved.
class IosDriveJobs internal constructor(private val scheduler: IosDriveScheduler) : DriveSchedule {
    private val scope = MainScope()
    private lateinit var worker: DriveWorker

    internal fun bind(drive: GoogleDriveExport?): GoogleDriveExport? {
        if (drive == null) return null
        worker = DriveWorker(scope, drive, scheduler::inspected, scheduler::finished)
        scheduler.attach(this)
        return drive
    }

    // DriveSchedule calls arrive from its locked queue on Dispatchers.Default.
    // Keep their order on the main queue, including cancellation on full erase.
    override fun request(wifiOnly: Boolean) {
        scope.launch { scheduler.request(wifiOnly) }
    }

    override fun cancel() {
        scope.launch { scheduler.cancel() }
    }

    fun inspectQueue() {
        worker.inspectQueue()
    }

    fun startSending() {
        worker.startSending()
    }

    // The system can expire a background task in the middle of a file.
    // The next pass reuses its stored ID and checks Google's receipt.
    fun stopSending() {
        worker.stopSending()
    }
}
