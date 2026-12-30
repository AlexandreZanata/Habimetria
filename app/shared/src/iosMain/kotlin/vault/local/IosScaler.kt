package vault.local

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import platform.CoreGraphics.CGImageRelease
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

actual fun platformScaler(): ImageScaler = IosScaler()

class IosScaler : ImageScaler {
    @OptIn(ExperimentalForeignApi::class)
    override fun scaleJpeg(bytes: ByteArray, maxEdge: Int): ByteArray {
        if (bytes.isEmpty()) throw LocalStoreException("empty image")
        // ImageIO already resampled and applied the EXIF transform once.
        val thumbnail = iosImageThumbnail(bytes, maxEdge)
        try {
            val jpeg = UIImageJPEGRepresentation(UIImage.imageWithCGImage(thumbnail), 0.8)
                ?: throw LocalStoreException("encode failed")
            return requireNotNull(jpeg.bytes).readBytes(jpeg.length.toInt())
        } finally { CGImageRelease(thumbnail) }
    }
}
