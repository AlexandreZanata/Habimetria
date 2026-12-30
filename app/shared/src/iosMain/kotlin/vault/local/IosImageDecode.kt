@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package vault.local

import kotlinx.cinterop.*
import platform.CoreFoundation.*
import platform.CoreGraphics.*
import platform.Foundation.*
import platform.ImageIO.*

// A retained CFData keeps the encoded bytes alive even if ImageIO defers
// decoding until the first draw, after Kotlin's pin has been released.
fun iosImageThumbnail(bytes: ByteArray, maxEdge: Int): CGImageRef {
    require(maxEdge > 0)
    val data = bytes.toCFData()
    try {
        val source = CGImageSourceCreateWithData(data, null) ?: error("undecodable photo")
        try {
            val options = NSMutableDictionary().apply {
                setValue(NSNumber(int = maxEdge), forKey = cfKey(kCGImageSourceThumbnailMaxPixelSize))
                setValue(NSNumber(bool = true), forKey = cfKey(kCGImageSourceCreateThumbnailFromImageAlways))
                setValue(NSNumber(bool = true), forKey = cfKey(kCGImageSourceCreateThumbnailWithTransform))
                setValue(NSNumber(bool = true), forKey = cfKey(kCGImageSourceShouldCacheImmediately))
            }
            val cfOptions = requireNotNull(CFBridgingRetain(options))
            try {
                return CGImageSourceCreateThumbnailAtIndex(source, 0u, cfOptions.reinterpret())
                    ?: error("undecodable photo thumbnail")
            } finally { CFRelease(cfOptions) }
        } finally { CFRelease(source) }
    } finally { CFRelease(data) }
}

private fun cfKey(key: CFStringRef?): String = CFBridgingRelease(CFRetain(key)) as? String
    ?: error("missing ImageIO option key")
