package vault.drive

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import io.ktor.client.engine.HttpClientEngineFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val GOOGLE_ACCOUNT = "com.google"
private const val ANSWER_TIMEOUT_MS = 30_000L
private val SCOPES = listOf(Scope(DRIVE_FILE_SCOPE))

// Permission through Google Identity Services. Google matches the app by
// application id and signature, so there is no client ID or key here. The
// app itself keeps no token: Google's services hand out a valid one.
class AndroidDriveAccess internal constructor(
    authorization: () -> AuthorizationClient,
    private val screen: DriveConsentScreen,
    engine: HttpClientEngineFactory<*>,
) : DriveAccess {
    constructor(context: Context, screen: DriveConsentScreen, engine: HttpClientEngineFactory<*>) :
        this({ Identity.getAuthorizationClient(context) }, screen, engine)

    private val client by lazy(authorization)
    private val revocation = TokenRevocation(engine)

    // Always asks which account, also when one was used before.
    override suspend fun connect(): DriveGrant = asking({ it }) {
        val request = AuthorizationRequest.builder().setRequestedScopes(SCOPES)
            .setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT).build()
        val first = client.authorize(request).inTime() ?: return@asking DriveGrant.Unreachable
        val question = first.pendingIntent ?: return@asking first.grantOr(DriveGrant.Refused)
        val answer = screen.open(question.intentSender)?.data ?: return@asking DriveGrant.Refused
        client.getAuthorizationResultFromIntent(answer).grantOr(DriveGrant.Refused)
    }

    // Naming the account matters on phones with more than one. An account
    // that left the phone, or an e-mail Google writes in another way than the
    // phone does, answers as refused: it is asked again without the name, and
    // whoever uses the token checks whose it is. Without a name nobody was
    // asked, so nobody refused.
    override suspend fun token(account: String?): DriveGrant {
        val named = account?.let { silently(it) }
        if (named != null && named != DriveGrant.NeedsUser && named != DriveGrant.Refused) return named
        return silently(null).let { if (it == DriveGrant.Refused) DriveGrant.Unreachable else it }
    }

    // Google answers with a screen to open when the permission is gone.
    private suspend fun silently(account: String?) = asking({ it }) {
        val request = AuthorizationRequest.builder().setRequestedScopes(SCOPES)
            .apply { if (account != null) setAccount(Account(account, GOOGLE_ACCOUNT)) }.build()
        val result = client.authorize(request).inTime() ?: return@asking DriveGrant.Unreachable
        if (result.hasResolution()) DriveGrant.NeedsUser else result.grantOr(DriveGrant.NeedsUser)
    }

    override suspend fun discard(token: String) = asking({ }) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build()).inTime()
        Unit
    }

    // One limit for all its steps: the user waits for the end of it.
    override suspend fun revoke(account: String?, permissionId: String?): Boolean = asking({ false }) {
        withTimeoutOrNull(ANSWER_TIMEOUT_MS) { if (account == null) revokeByToken() else revokeAccount(account) } ?: false
    }

    private suspend fun revokeAccount(account: String): Boolean {
        val request = RevokeAccessRequest.builder().setAccount(Account(account, GOOGLE_ACCOUNT)).setScopes(SCOPES).build()
        client.revokeAccess(request).await()
        return true
    }

    // Without a name Google asking for a person proves nothing: with two
    // accounts on the phone it may only want to know which one, and the
    // permission is still there. Only a revoked token counts as told.
    private suspend fun revokeByToken(): Boolean = when (val grant = token(null)) {
        is DriveGrant.Granted -> revocation.revoke(grant.token).also { discard(grant.token) }
        else -> false
    }

    private fun AuthorizationResult.grantOr(missing: DriveGrant): DriveGrant {
        val token = accessToken
        return if (token != null && DRIVE_FILE_SCOPE in grantedScopes) DriveGrant.Granted(token) else missing
    }

    private suspend fun <T> Task<T>.inTime(): T? = withTimeoutOrNull(ANSWER_TIMEOUT_MS) { await() }

    // Whoever asks always gets an answer, unless the caller itself gave up.
    private suspend fun <T> asking(failed: (DriveGrant) -> T, ask: suspend () -> T): T = try {
        ask()
    } catch (e: CancellationException) {
        currentCoroutineContext().ensureActive()
        logDriveProblem("authorization cancelled by Google services")
        failed(DriveGrant.Unreachable)
    } catch (e: ApiException) {
        failed(e.toGrant())
    } catch (e: Exception) {
        // Such as Google services too old for this call.
        logDriveProblem("authorization unavailable: ${e.javaClass.simpleName}")
        failed(DriveGrant.Unreachable)
    }
}
