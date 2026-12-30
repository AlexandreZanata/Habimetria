package vault.google

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import vault.drive.DRIVE_FILE_SCOPE
import vault.drive.DriveAccess
import vault.drive.DriveGrant

internal interface DriveSecret {
    fun read(): String?
    fun write(value: String)
    fun erase()
}

// Google Play Services holds this grant on Android. On iOS keep only
// the refresh token, in a separate device-only item in the Keychain.
internal class GoogleDriveAccess(private val google: GoogleOAuth, private val secret: DriveSecret) : DriveAccess {
    private val gate = Mutex()

    override suspend fun connect() = grant {
        val result = google.connect()
        if (DRIVE_FILE_SCOPE !in result.scopes()) return@grant DriveGrant.Refused
        val access = result.access()
        val refresh = requireNotNull(result.field("refresh_token"))
        secret.write(refresh)
        access
    }

    // No browser, even on a refusal. DriveDelivery checks each new token's
    // account with Drive before it can send the first byte.
    override suspend fun token(account: String?) = grant {
        val saved = secret.read() ?: return@grant DriveGrant.NeedsUser
        val result = google.refresh(saved)
        if ("scope" in result && DRIVE_FILE_SCOPE !in result.scopes()) return@grant DriveGrant.NeedsUser
        val access = result.access()
        result.field("refresh_token")?.let(secret::write)
        access
    }

    // DriveCalls holds the only access token. The next call always refreshes.
    override suspend fun discard(token: String) = Unit

    override suspend fun revoke(account: String?): Boolean = withContext(Dispatchers.Default) {
        try {
            gate.withLock {
                val saved = try { secret.read() } finally { secret.erase() }
                saved != null && google.revoke(saved)
            }
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            false
        }
    }

    private suspend fun grant(action: suspend () -> DriveGrant): DriveGrant = withContext(Dispatchers.Default) {
        try {
            gate.withLock { action() }
        } catch (_: ConsentClosed) {
            DriveGrant.Refused
        } catch (e: GrantFailure) {
            e.reason
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            DriveGrant.Unreachable
        }
    }

    private fun JsonObject.scopes() = field("scope").orEmpty().split(' ')
    private fun JsonObject.access() = DriveGrant.Granted(requireNotNull(field("access_token")))
}
