package vault.google

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import vault.drive.DRIVE_FILE_SCOPE
import vault.drive.DriveAccess
import vault.drive.DriveGrant

@Serializable
internal class DriveCredential(val permissionId: String, val refreshToken: String)

internal interface DriveSecret {
    fun read(): DriveCredential?
    fun write(value: DriveCredential)
    fun erase()
}

// Google Play Services holds this grant on Android. On iOS the refresh
// token and its verified owner share one device-only Keychain item.
internal class GoogleDriveAccess(private val google: GoogleOAuth, private val secret: DriveSecret) : DriveAccess {
    private val gate = Mutex()

    override suspend fun connect() = grant {
        val result = google.connect()
        if (DRIVE_FILE_SCOPE !in result.scopes()) return@grant DriveGrant.Refused
        val token = requireNotNull(result.field("access_token"))
        val refresh = requireNotNull(result.field("refresh_token"))
        DriveGrant.Granted(token) { owner, persist ->
            gate.withLock {
                val previous = secret.read()
                secret.write(DriveCredential(owner, refresh))
                try {
                    persist()
                } catch (failure: Throwable) {
                    if (previous == null) secret.erase() else secret.write(previous)
                    throw failure
                }
            }
        }
    }

    // No browser, even on a refusal. DriveDelivery checks each new token's
    // account with Drive before it can send the first byte.
    override suspend fun token(account: String?) = grant {
        val saved = secret.read() ?: return@grant DriveGrant.NeedsUser
        val result = google.refresh(saved.refreshToken)
        if ("scope" in result && DRIVE_FILE_SCOPE !in result.scopes()) return@grant DriveGrant.NeedsUser
        val access = result.access()
        result.field("refresh_token")?.let { secret.write(DriveCredential(saved.permissionId, it)) }
        access
    }

    // DriveCalls holds the only access token. The next call always refreshes.
    override suspend fun discard(token: String) = Unit

    override suspend fun revoke(account: String?, permissionId: String?): Boolean = withContext(Dispatchers.Default) {
        try {
            gate.withLock {
                val saved = try { secret.read() } finally { secret.erase() }
                // An interrupted account switch may leave different owners
                // in Keychain and on disk. Never revoke the other account.
                saved != null && saved.permissionId == permissionId && google.revoke(saved.refreshToken)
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
