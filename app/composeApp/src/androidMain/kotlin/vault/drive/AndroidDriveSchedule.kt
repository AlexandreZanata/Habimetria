package vault.drive

import android.annotation.SuppressLint
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

// The only job of the app. One for the whole queue: a new request takes
// the place of the earlier one, with its own network condition.
private const val UPLOAD_JOB_ID = 1

// Kept by the system across restarts of the phone. After failures each try
// waits longer, up to five hours; a new request starts from the beginning.
class AndroidDriveSchedule(private val context: Context) : DriveSchedule {
    private val scheduler: JobScheduler get() = context.getSystemService(JobScheduler::class.java)

    // A build without the feature lacks the permissions and never comes here.
    @SuppressLint("MissingPermission")
    override fun request(wifiOnly: Boolean) {
        val network = if (wifiOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY
        val job = JobInfo.Builder(UPLOAD_JOB_ID, ComponentName(context, DriveUploadJob::class.java))
            .setRequiredNetworkType(network)
            .setBackoffCriteria(JobInfo.DEFAULT_INITIAL_BACKOFF_MILLIS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .setPersisted(true)
            .build()
        if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) logDriveProblem("upload job refused by the system")
    }

    override fun cancel() = scheduler.cancel(UPLOAD_JOB_ID)
}
