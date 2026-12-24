@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.account

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

internal fun iosAccountFolder(filesDir: String): Path = "$filesDir/account-installation-v1".toPath()

/** Creates the folder and keeps it out of iCloud and computer backups. */
internal fun prepareIosAccountFolder(folder: Path) {
    FileSystem.SYSTEM.createDirectories(folder)
    val url = NSURL.fileURLWithPath(folder.toString())
    if (!url.setResourceValue(NSNumber(bool = true), NSURLIsExcludedFromBackupKey, null))
        throw SessionFailure("storage_unavailable")
}
