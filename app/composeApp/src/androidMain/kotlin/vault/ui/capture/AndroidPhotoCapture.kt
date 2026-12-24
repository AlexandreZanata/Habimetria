package vault.ui.capture

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import vault.api.AppContext
import vault.ui.files.sharedFileUri

// The system camera takes the photo in its own process and writes the
// exact JPEG into `targetPath`, private storage that survives this
// process. One instance serves the whole process: a new Activity only
// brings a new launcher, so rotating the phone keeps the shot waiting.
class AndroidPhotoCapture : PhotoCapture {
    private var launcher: ActivityResultLauncher<Uri>? = null
    private var waiting: CancellableContinuation<Boolean>? = null

    fun attach(launcher: ActivityResultLauncher<Uri>) {
        this.launcher = launcher
    }

    fun detach(launcher: ActivityResultLauncher<Uri>) {
        if (this.launcher === launcher) this.launcher = null
    }

    fun onResult(taken: Boolean) {
        waiting?.let {
            waiting = null
            if (it.isActive) it.resume(taken)
        }
    }

    override suspend fun capture(targetPath: String): CaptureResult {
        val camera = launcher ?: return CaptureResult.Failure(CaptureFailure.FAILED)
        val target = File(targetPath)
        val taken = try {
            withContext(Dispatchers.Main.immediate) { launch(camera, target) }
        } catch (_: ActivityNotFoundException) {
            return CaptureResult.Failure(CaptureFailure.NO_CAMERA)
        } catch (_: SecurityException) {
            return CaptureResult.Failure(CaptureFailure.PERMISSION_DENIED)
        }
        val bytes = withContext(Dispatchers.IO) { if (target.exists()) target.readBytes() else ByteArray(0) }
        return when {
            bytes.isNotEmpty() -> CaptureResult.Photo(bytes)
            taken -> CaptureResult.Failure(CaptureFailure.FAILED)
            else -> CaptureResult.Failure(CaptureFailure.CANCELLED)
        }
    }

    private suspend fun launch(camera: ActivityResultLauncher<Uri>, target: File): Boolean {
        target.parentFile?.mkdirs()
        val uri = AppContext.app.sharedFileUri(target)
        return suspendCancellableCoroutine { continuation ->
            waiting?.cancel()
            waiting = continuation
            continuation.invokeOnCancellation { if (waiting === continuation) waiting = null }
            try {
                camera.launch(uri)
            } catch (e: Exception) {
                waiting = null
                continuation.resumeWith(Result.failure(e))
            }
        }
    }
}
