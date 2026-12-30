package vault.ui.capture

import okio.FileSystem
import okio.Path.Companion.toPath

// Permission to read the device location, asked once and in context.
interface LocationAccess {
    fun isGranted(): Boolean

    // iOS only exposes a Settings toggle after the first OS permission request.
    fun canRequestAfterDeferral(): Boolean = false

    suspend fun request()

    // Asks the platform for a fresh fix without waiting for it.
    fun warmUp()
}

object NoLocationAccess : LocationAccess {
    override fun isGranted() = true
    override suspend fun request() = Unit
    override fun warmUp() = Unit
}

// Remembers that the question was already answered, whatever the answer.
class LocationPrompt(private val filesDir: String, private val fs: FileSystem = FileSystem.SYSTEM) {
    private fun marker() = "$filesDir/vault/location_asked".toPath()

    fun alreadyAsked(): Boolean = fs.exists(marker())

    fun markAsked() {
        fs.createDirectories(marker().parent!!)
        fs.write(marker()) { writeUtf8("1") }
    }
}
