package vault.ui.account

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import vault.account.AccountProfile
import vault.account.AccountSessions
import vault.account.DeviceSession
import vault.account.LogoutResult
import vault.account.SessionFailure
import vault.account.accountProof
import vault.account.devices
import vault.account.logout
import vault.account.profile
import vault.account.revokeDevice
import vault.ui.userErrorMessage

// The signed-out and signed-in screens over one hosted service. Passwords
// and codes live only in memory, never in saved state.
@Stable
class AccountState internal constructor(private val sessions: AccountSessions, private val scope: CoroutineScope) {
    var profile by mutableStateOf<AccountProfile?>(null)
        private set
    var devices by mutableStateOf<List<DeviceSession>?>(null)
        private set
    var hasSaved by mutableStateOf(false)
        private set
    var opened by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    // The saved credentials cannot be read or belong to another service;
    // only erasing them helps.
    var canForget by mutableStateOf(false)
        private set

    fun open() = run {
        sessions.validateOrigin()
        hasSaved = sessions.hasSavedSession()
        opened = true
    }

    fun clearFeedback() {
        message = null
        error = null
    }

    fun login(email: String, password: String, onDone: () -> Unit) = run {
        sessions.login(email.trim(), password)
        hasSaved = true
        onDone()
        load()
    }

    fun resume() = run { load() }

    fun refresh() = run {
        devices = null
        load()
    }

    fun requestVerification(email: String) = run {
        sessions.enrollment().requestVerification(email.trim())
        message = AccountStrings.verificationSent
    }

    fun verify(proof: String, password: String, onDone: () -> Unit) = run {
        sessions.enrollment().verify(accountProof(proof, "verificar"), password)
        onDone()
        message = AccountStrings.verified
    }

    fun requestRecovery(email: String) = run {
        sessions.enrollment().requestRecovery(email.trim())
        message = AccountStrings.recoverySent
    }

    fun reset(proof: String, password: String, confirmation: String, onDone: () -> Unit) = run {
        sessions.enrollment().resetPassword(accountProof(proof, "recuperar"), password, confirmation)
        onDone()
        message = AccountStrings.passwordChanged
    }

    fun revoke(deviceId: String) = run {
        sessions.revokeDevice(deviceId)
        if (sessions.currentUser.value == null) {
            signedOut()
        } else {
            devices = null
            devices = sessions.devices()
        }
    }

    fun signOut() = run {
        val result: LogoutResult = sessions.logout()
        signedOut()
        message = if (result.remoteRevoked) AccountStrings.signedOut else AccountStrings.signedOutLocally
    }

    fun forgetCredentials() = run {
        sessions.forget()
        signedOut()
        // They were what kept the service from opening.
        opened = true
        message = AccountStrings.credentialsForgotten
    }

    private suspend fun load() {
        profile = sessions.profile()
        devices = sessions.devices()
    }

    private fun signedOut() {
        profile = null
        devices = null
        hasSaved = false
    }

    private fun run(work: suspend () -> Unit) {
        if (busy) return
        busy = true
        clearFeedback()
        scope.launch {
            try {
                work()
                canForget = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionFailure) {
                if (e.code == "authentication_required" || e.code == "sign_in_required") {
                    profile = null
                    devices = null
                }
                if (e.code == "authentication_required") hasSaved = false
                canForget = e.code == "storage_unavailable" || e.code == "origin_mismatch"
                error = AccountStrings.error(e.code)
            } catch (e: Exception) {
                error = userErrorMessage(e)
            } finally {
                busy = false
            }
        }
    }
}
