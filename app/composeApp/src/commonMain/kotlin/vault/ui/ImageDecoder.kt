package vault.ui

import androidx.compose.ui.graphics.ImageBitmap

// Reads an image file at screen size, upright. Null when the file is
// missing or is not an image. Never call it on the main thread.
expect fun decodeImage(path: String, maxEdge: Int): ImageBitmap?
