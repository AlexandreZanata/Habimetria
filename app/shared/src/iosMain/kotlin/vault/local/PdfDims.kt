package vault.local

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.alloc
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFCopyDescription
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryGetValue
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFNumberRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFAllocatorDefault
import platform.Foundation.NSDate
import platform.Foundation.NSISO8601DateFormatWithFractionalSeconds
import platform.Foundation.NSISO8601DateFormatWithInternetDateTime
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.ImageIO.kCGImagePropertyOrientation

actual fun imageInfo(bytes: ByteArray): PhotoDisplay? {
    if (bytes.isEmpty()) return null
    return readDims(bytes)
}

@OptIn(ExperimentalForeignApi::class)
private fun readDims(bytes: ByteArray): PhotoDisplay? = memScoped {
    val data = bytes.usePinned {
        CFDataCreate(kCFAllocatorDefault, it.addressOf(0).reinterpret(), bytes.size.convert())
    } ?: return null
    try {
        val source = CGImageSourceCreateWithData(data, null) ?: return null
        try {
            val props = CGImageSourceCopyPropertiesAtIndex(source, 0u, null) ?: return null
            try {
                val width = numberProp(props, kCGImagePropertyPixelWidth) ?: return null
                val height = numberProp(props, kCGImagePropertyPixelHeight) ?: return null
                if (width <= 0 || height <= 0) return null
                val orientation = numberProp(props, kCGImagePropertyOrientation)?.toInt()?.takeIf { it in 1..8 } ?: 1
                val displayed = orientedDimensions(width.toInt(), height.toInt(), orientation)
                PhotoDisplay(width.toInt(), height.toInt(), displayed.width, displayed.height, orientation)
            } finally { CFRelease(props) }
        } finally { CFRelease(source) }
    } finally { CFRelease(data) }
}

@OptIn(ExperimentalForeignApi::class)
private fun numberProp(props: CFDictionaryRef?, key: CFStringRef?): Double? = memScoped {
    val raw = CFDictionaryGetValue(props, key) as CFNumberRef? ?: return null
    val value = alloc<DoubleVar>()
    if (platform.CoreFoundation.CFNumberGetValue(raw, platform.CoreFoundation.kCFNumberDoubleType, value.ptr)) value.value else null
}

// The system parser accepts a fraction or its absence, never both.
private fun parsedInstant(iso: String): NSDate? =
    listOf(NSISO8601DateFormatWithInternetDateTime, NSISO8601DateFormatWithInternetDateTime or NSISO8601DateFormatWithFractionalSeconds)
        .firstNotNullOfOrNull { options -> NSISO8601DateFormatter().apply { formatOptions = options }.dateFromString(iso) }

// The offset is the one in force on that day, not today's.
actual fun formatSealedAtDevice(iso: String): String {
    val date = parsedInstant(iso) ?: return iso
    return formatDeviceTime(iso, (NSTimeZone.localTimeZone.secondsFromGMTForDate(date) / 60).toInt()) ?: iso
}

actual fun imageDimensions(bytes: ByteArray): ImageDims? = imageInfo(bytes)?.dimensions()
