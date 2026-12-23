package vault.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.Image

// Skia applies the EXIF orientation while decoding. Callers pass the
// already scaled derivative, so maxEdge needs no second resampling.
actual fun decodeImage(path: String, maxEdge: Int): ImageBitmap? {
    val file = path.toPath()
    if (!FileSystem.SYSTEM.exists(file)) return null
    val bytes = FileSystem.SYSTEM.read(file) { readByteArray() }
    return Image.makeFromEncoded(bytes).toComposeImageBitmap()
}
