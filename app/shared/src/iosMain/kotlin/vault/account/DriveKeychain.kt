package vault.account

import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.google.DriveCredential
import vault.google.DriveSecret

// The device may be locked again when iOS runs a queued upload. Keep its
// installation marker outside drive/, which disconnect deletes before revoke.
internal class DriveKeychain(filesDir: String) : DriveSecret {
    private val folder = "$filesDir/vault/drive-installation-v1".toPath()
    private val marker = SessionInstallation(FileSystem.SYSTEM, folder / "installation")
    private val item = KeychainSessionItem("habimetria.drive.v1", background = true)

    override fun read(): DriveCredential? {
        prepare()
        val bytes = item.read() ?: return null
        return try {
            Json.decodeFromString(DriveCredential.serializer(), bytes.decodeToString(throwOnInvalidSequence = true))
        } catch (_: IllegalArgumentException) {
            // An unbound token from an older build requires fresh consent.
            null
        } finally { bytes.fill(0) }
    }

    override fun write(value: DriveCredential) {
        prepare()
        val bytes = Json.encodeToString(DriveCredential.serializer(), value).encodeToByteArray()
        try { item.write(bytes) } finally { bytes.fill(0) }
    }

    override fun erase() = item.delete()

    private fun prepare() {
        prepareIosAccountFolder(folder)
        marker.prepare(item::delete)
    }
}
