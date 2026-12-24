package vault.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import vault.local.decodeOrientedAndroid

actual fun decodeImage(path: String, maxEdge: Int): ImageBitmap? {
    val file = File(path)
    return if (file.exists()) decodeOrientedAndroid(file.readBytes(), maxEdge).asImageBitmap() else null
}
