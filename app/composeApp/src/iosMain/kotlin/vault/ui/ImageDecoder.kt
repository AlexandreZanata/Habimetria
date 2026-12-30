package vault.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.Image
import vault.local.imageInfo
import vault.local.platformScaler

actual fun decodeImage(path: String, maxEdge: Int): ImageBitmap? {
    val file = path.toPath()
    if (!FileSystem.SYSTEM.exists(file)) return null
    val bytes = FileSystem.SYSTEM.read(file) { readByteArray() }
    val info = imageInfo(bytes) ?: return null
    // A missing derivative falls back to the full camera original. Bound
    // that decode with ImageIO before giving pixels to the Compose viewer.
    val normalized = if (info.orientation == 1 && maxOf(info.displayWidth, info.displayHeight) <= maxEdge) bytes
        else platformScaler().scaleJpeg(bytes, maxEdge)
    return Image.makeFromEncoded(normalized).toComposeImageBitmap()
}
