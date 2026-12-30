package vault.ui.capture

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.coroutines.resume

// Swift owns the UIKit presentation and AVFoundation. The only bytes
// accepted by the shared capture flow are the pending, atomic JPEG file.
interface IosCamera {
    fun present(targetPath: String, reply: IosCameraReply)
}

class IosCameraReply internal constructor(private val finish: (CaptureFailure?) -> Unit) {
    fun saved() = finish(null)
    fun cancelled() = finish(CaptureFailure.CANCELLED)
    fun denied() = finish(CaptureFailure.PERMISSION_DENIED)
    fun unavailable() = finish(CaptureFailure.NO_CAMERA)
    fun failed() = finish(CaptureFailure.FAILED)
}

class IosPhotoCapture(private val camera: IosCamera) : PhotoCapture {
    override suspend fun capture(targetPath: String): CaptureResult {
        val failure = withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine<CaptureFailure?> { continuation ->
                camera.present(targetPath, IosCameraReply {
                    if (continuation.isActive) continuation.resume(it)
                })
            }
        }
        if (failure != null) return CaptureResult.Failure(failure)
        return withContext(Dispatchers.IO) {
            val bytes = FileSystem.SYSTEM.read(targetPath.toPath()) { readByteArray() }
            if (bytes.isEmpty()) CaptureResult.Failure(CaptureFailure.FAILED)
            else CaptureResult.Photo(bytes)
        }
    }
}
