package vault.drive

import android.content.IntentSender
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

// Google's account and permission screens. One instance serves the whole
// process, so a recreated Activity still delivers the answer to who asked.
// Used on the main thread only.
class DriveConsentScreen {
    private var launcher: ActivityResultLauncher<IntentSenderRequest>? = null
    private var waiting: CancellableContinuation<ActivityResult?>? = null

    fun attach(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        this.launcher = launcher
    }

    // `closing`: the Activity ends for good and takes Google's screen with
    // it, so whoever waits is answered now instead of waiting forever. An
    // Activity that ends late says nothing about the one that replaced it.
    fun detach(launcher: ActivityResultLauncher<IntentSenderRequest>, closing: Boolean) {
        if (this.launcher !== launcher) return
        this.launcher = null
        if (closing) onResult(null)
    }

    fun onResult(result: ActivityResult?) {
        waiting?.let {
            waiting = null
            if (it.isActive) it.resume(result)
        }
    }

    // Null when the screen could not open or closed without an answer.
    suspend fun open(screen: IntentSender): ActivityResult? = withContext(Dispatchers.Main.immediate) {
        val opener = launcher ?: return@withContext null
        onResult(null)
        suspendCancellableCoroutine { continuation ->
            waiting = continuation
            continuation.invokeOnCancellation { if (waiting === continuation) waiting = null }
            try {
                opener.launch(IntentSenderRequest.Builder(screen).build())
            } catch (_: RuntimeException) {
                // The Activity was closing, or the screen is not there any more.
                onResult(null)
            }
        }
    }
}
