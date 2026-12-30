@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.account

import io.ktor.client.HttpClient
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import vault.api.platformEngine
import vault.drive.DriveAccess
import vault.google.GoogleDriveAccess
import vault.google.GoogleOAuth
import vault.google.googleTransport

// Only the app knows the presenting window. Either grant may be absent
// from the build. Erasing also forgets an older build's Drive credential.
class IosGoogleConsent(
    filesDir: String,
    client: String?,
    open: suspend (address: String, scheme: String) -> String?,
) {
    private val secret = DriveKeychain(filesDir)
    private val google = client?.let {
        GoogleOAuth(it, ::randomBytes, open) { HttpClient(platformEngine()) { googleTransport() } }
    }

    fun entry(server: String): GoogleEntry? = google?.entry(server)
    val driveAccess: DriveAccess? = google?.let { GoogleDriveAccess(it, secret) }

    fun eraseDriveSecret() = secret.erase()
}

private fun randomBytes() = ByteArray(32).apply {
    usePinned { check(SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) == errSecSuccess) }
}
