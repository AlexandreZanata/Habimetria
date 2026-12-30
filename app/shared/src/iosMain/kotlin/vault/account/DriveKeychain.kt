package vault.account

import okio.FileSystem
import okio.Path.Companion.toPath
import vault.google.DriveSecret

// The device may be locked again when iOS runs a queued upload. Keep its
// installation marker outside drive/, which disconnect deletes before revoke.
internal class DriveKeychain(filesDir: String) : DriveSecret {
    private val folder = "$filesDir/vault/drive-installation-v1".toPath()
    private val marker = SessionInstallation(FileSystem.SYSTEM, folder / "installation")
    private val item = KeychainSessionItem("habimetria.drive.v1", background = true)

    override fun read(): String? {
        prepare()
        val bytes = item.read() ?: return null
        return try { bytes.decodeToString(throwOnInvalidSequence = true) } finally { bytes.fill(0) }
    }

    override fun write(value: String) {
        prepare()
        val bytes = value.encodeToByteArray()
        try { item.write(bytes) } finally { bytes.fill(0) }
    }

    override fun erase() = item.delete()

    private fun prepare() {
        prepareIosAccountFolder(folder)
        marker.prepare(item::delete)
    }
}
