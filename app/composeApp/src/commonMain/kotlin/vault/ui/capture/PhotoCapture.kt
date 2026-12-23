package vault.ui.capture

enum class CaptureFailure { CANCELLED, PERMISSION_DENIED, NO_CAMERA, FAILED }

sealed interface CaptureResult {
    // `bytes` are exactly what the camera produced.
    class Photo(val bytes: ByteArray) : CaptureResult
    data class Failure(val reason: CaptureFailure) : CaptureResult
}

// The platform camera. `targetPath` is where the shot must land when the
// camera runs in another process, so it outlives this one.
interface PhotoCapture {
    suspend fun capture(targetPath: String): CaptureResult
}

// Null means nothing to say: the user closed the camera on purpose.
fun captureMessage(reason: CaptureFailure): String? = when (reason) {
    CaptureFailure.CANCELLED -> null
    CaptureFailure.PERMISSION_DENIED -> "Permita o uso da câmera nos ajustes do celular para fotografar."
    CaptureFailure.NO_CAMERA -> "Nenhum aplicativo de câmera foi encontrado neste celular."
    CaptureFailure.FAILED -> "A foto não foi salva. Tente de novo."
}
