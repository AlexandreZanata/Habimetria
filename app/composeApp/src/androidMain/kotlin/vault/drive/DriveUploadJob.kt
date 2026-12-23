package vault.drive

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import vault.HabimetriaApp

// One pass over the queue, started by the system when there is a network
// that fits. It may be what starts the process: it needs the export only,
// opens it away from the main thread and never touches the interface.
class DriveUploadJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var current: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as HabimetriaApp
        current = scope.launch {
            val result = try {
                app.drive?.run() ?: DriveRun.STOPPED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logDriveProblem("run failed: ${e.javaClass.simpleName}")
                DriveRun.RETRY
            }
            jobFinished(params, result == DriveRun.RETRY)
        }
        return true
    }

    // No network, no time left or a newer request. The file being sent
    // starts again in the next run. The system ignores the answer when the
    // job was cancelled or replaced.
    override fun onStopJob(params: JobParameters): Boolean {
        current?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
