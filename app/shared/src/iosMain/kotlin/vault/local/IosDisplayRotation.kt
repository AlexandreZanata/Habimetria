@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import kotlinx.cinterop.readBytes
import kotlinx.cinterop.useContents
import platform.CoreGraphics.*
import platform.UIKit.*
import kotlin.math.PI

// Input is the bounded, EXIF-normalized derivative, never the original.
// UIKit's positive rotation is clockwise in its top-left coordinate system.
actual fun rotateDisplayBytes(bytes: ByteArray, degrees: Int): ByteArray {
    requireDisplayRotation(degrees)
    if (degrees == 0) return bytes
    val image = iosImageThumbnail(bytes, PREVIEW_MAX_EDGE)
    val source = try { UIImage.imageWithCGImage(image) } finally { CGImageRelease(image) }
    val w = source.size.useContents { width }
    val h = source.size.useContents { height }
    val width = if (degrees == 180) w else h
    val height = if (degrees == 180) h else w
    UIGraphicsBeginImageContextWithOptions(CGSizeMake(width, height), true, 1.0)
    try {
        val context = UIGraphicsGetCurrentContext() ?: throw LocalStoreException("rotation context unavailable")
        CGContextTranslateCTM(context, width / 2, height / 2)
        CGContextRotateCTM(context, degrees * PI / 180.0)
        source.drawInRect(CGRectMake(-w / 2, -h / 2, w, h))
        val rendered = UIGraphicsGetImageFromCurrentImageContext() ?: throw LocalStoreException("rotation failed")
        val jpeg = UIImageJPEGRepresentation(rendered, 0.85) ?: throw LocalStoreException("encode failed")
        return requireNotNull(jpeg.bytes).readBytes(jpeg.length.toInt())
    } finally { UIGraphicsEndImageContext() }
}
