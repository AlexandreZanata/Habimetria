package vault.account

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

private const val FORGET_TIMEOUT_MS = 5_000L

// Google remembers on the phone which account entered here. Forgetting it is
// a courtesy to whoever uses the phone next, never a reason to keep the person
// in, so a failure ends in the log. It takes no permission back: revoking
// would end the one of Google Drive too.
class GoogleChoice internal constructor(private val credentials: () -> CredentialManager) {
    constructor(context: Context) : this({ CredentialManager.create(context) })

    suspend fun forget() {
        try {
            withTimeoutOrNull(FORGET_TIMEOUT_MS) { credentials().clearCredentialState(ClearCredentialStateRequest()) }
                ?: logAccountProblem("choice not forgotten in time")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logAccountProblem("choice not forgotten: ${e.javaClass.simpleName}")
        }
    }
}
