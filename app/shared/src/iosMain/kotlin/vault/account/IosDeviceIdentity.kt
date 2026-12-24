package vault.account

import okio.FileSystem

/** Beside the installation marker, in the folder kept out of backups. */
fun iosDeviceIdentity(filesDir: String): DeviceIdentity {
    val folder = iosAccountFolder(filesDir)
    return DeviceIdentity(FileSystem.SYSTEM, folder / "device-id") { prepareIosAccountFolder(folder) }
}
