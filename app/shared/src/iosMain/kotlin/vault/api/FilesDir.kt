@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.api

import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import vault.local.FreeSpace

// Keep the existing layout: the first vault is the app root, the second
// holds Room and the originals. Account and import folders share the root.
actual fun appFilesDir(): String = checkNotNull(
    NSFileManager.defaultManager.URLForDirectory(
        NSDocumentDirectory, NSUserDomainMask, null, true, null,
    )?.path,
) + "/vault"

// Do this before opening Room, even for a background launch. A restored
// database and photos would lack the signing key of this installation.
// A full erase preserves the excluded root and the open database.
fun prepareIosLocalStore(): Boolean {
    val root = appFilesDir().toPath()
    return try {
        FileSystem.SYSTEM.createDirectories(root / "vault")
        val url = NSURL.fileURLWithPath(root.toString())
        url.setResourceValue(NSNumber(bool = true), NSURLIsExcludedFromBackupKey, null)
    } catch (_: IOException) {
        false
    }
}

// The PDF estimate is compared to space on this volume, never transmitted.
fun iosFreeSpace(): FreeSpace = FreeSpace {
    val attributes = NSFileManager.defaultManager.attributesOfFileSystemForPath(appFilesDir(), null)
    (attributes?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue
}
