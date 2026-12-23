package vault.local

import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

// Derivative images (thumbnail + preview) decoded from the immutable
// original at capture time. The original is never modified, rotated or
// recompressed by this process; derivatives are recreatable and carry
// no trust weight.
const val THUMB_MAX_EDGE = 320
const val PREVIEW_MAX_EDGE = 1600

interface ImageScaler {
    // Returns JPEG bytes scaled to fit maxEdge, aspect preserved.
    fun scaleJpeg(bytes: ByteArray, maxEdge: Int): ByteArray
}

expect fun platformScaler(): ImageScaler

// List, viewer and cover may ask for the same picture at once, each from
// its own store instance. One photo always maps to the same lock; two
// photos sharing one only wait a little longer.
private val derivativeLocks = List(16) { blockingLock() }

private fun lockFor(evidenceId: String): BlockingLock =
    derivativeLocks[(evidenceId.hashCode() and Int.MAX_VALUE) % derivativeLocks.size]

class DerivativeStore(
    private val fs: FileSystem,
    private val filesDir: String,
    private val scaler: ImageScaler,
) {
    private fun dir(): String = "$filesDir/vault/derivatives"

    fun thumbPath(evidenceId: String): String = "${dir()}/${evidenceId}_thumb.jpg"

    fun previewPath(evidenceId: String): String = "${dir()}/${evidenceId}_preview.jpg"

    // Idempotent: complete derivatives are left untouched, empty or
    // truncated ones are replaced.
    fun ensureDerivatives(evidenceId: String, original: ByteArray) = lockFor(evidenceId).hold {
        fs.createDirectories(dir().toPath())
        publish(thumbPath(evidenceId).toPath(), original, THUMB_MAX_EDGE)
        publish(previewPath(evidenceId).toPath(), original, PREVIEW_MAX_EDGE)
    }

    // Readers never see a half-written file: it appears under its final
    // name only once complete.
    private fun publish(target: Path, original: ByteArray, maxEdge: Int) {
        if (usable(target)) return
        val scaled = scaler.scaleJpeg(original, maxEdge)
        if (scaled.isEmpty()) throw LocalStoreException("empty derivative")
        val tmp = temporary(target)
        fs.write(tmp) { write(scaled) }
        fs.atomicMove(tmp, target)
    }

    private fun temporary(target: Path): Path = "$target.tmp".toPath()

    private fun usable(path: Path): Boolean = try {
        fs.exists(path) && isCompleteJpeg(fs.read(path) { readByteArray() })
    } catch (_: IOException) {
        false
    }

    fun hasDerivatives(evidenceId: String): Boolean =
        usable(thumbPath(evidenceId).toPath()) && usable(previewPath(evidenceId).toPath())

    fun deleteDerivatives(evidenceId: String) = lockFor(evidenceId).hold {
        for (path in listOf(thumbPath(evidenceId), previewPath(evidenceId)).map { it.toPath() }) {
            fs.delete(temporary(path), mustExist = false)
            fs.delete(path, mustExist = false)
        }
    }

    // Grids decode the small thumb; rows captured before derivatives
    // existed fall back to the original file.
    fun displayPath(evidenceId: String, originalPath: String): String =
        if (usable(thumbPath(evidenceId).toPath())) thumbPath(evidenceId) else originalPath

    // Lazy repair for views: regenerates a missing or broken thumb from
    // the original on demand. Codec failures keep the original as the
    // source of truth instead of failing the view.
    fun ensureForDisplay(evidenceId: String, originalPath: String): String = lockFor(evidenceId).hold {
        if (!usable(thumbPath(evidenceId).toPath()) && fs.exists(originalPath.toPath())) {
            try {
                ensureDerivatives(evidenceId, fs.read(originalPath.toPath()) { readByteArray() })
            } catch (_: Exception) {
                // Fall through to the original below.
            }
        }
        displayPath(evidenceId, originalPath)
    }
}
