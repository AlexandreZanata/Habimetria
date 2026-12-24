package vault.account

import android.content.Context
import okio.FileSystem
import okio.Path.Companion.toOkioPath

/** Beside the encrypted session, in the folder that Android never backs up. */
fun androidDeviceIdentity(context: Context, namespace: String = "main"): DeviceIdentity {
    require(namespace.matches(Regex("[a-z0-9_-]{1,40}")))
    val folder = context.applicationContext.noBackupFilesDir.toOkioPath() / "account-$namespace"
    return DeviceIdentity(FileSystem.SYSTEM, folder / "device-id") { FileSystem.SYSTEM.createDirectories(folder) }
}
