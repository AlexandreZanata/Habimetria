package vault.ui.account

import kotlinx.coroutines.withTimeoutOrNull
import vault.account.AccountSessions
import vault.account.SessionFailure
import vault.account.SessionVault
import vault.account.logout

// Long enough for a slow connection, short enough for somebody who is
// waiting for the phone to be erased.
private const val TELL_MS = 10_000L

// What an account leaves on this phone: the saved session, the random id of
// the phone and Google's memory of the choice. It exists also in builds
// without the account, because an update does not erase them.
class AccountTraces(
    private val vault: SessionVault,
    private val forgetPhone: suspend () -> Unit,
    private val forgetGoogle: suspend () -> Unit,
) {
    // An access that cannot be read is an access too.
    suspend fun hasSession(): Boolean = attempt { vault.read() != null } ?: true

    // Said before the full erase is confirmed. Null when nobody entered.
    suspend fun warning(pages: AccountPages): String? = when {
        !hasSession() -> null
        attempt { vault.read()?.deletionAsked == true } == true -> DeletionStrings.eraseForgetsRequest(pages.deletion)
        else -> DeletionStrings.eraseKeepsAccount(pages.deletion)
    }

    // For the full erase of the phone. The server is told if it answers in
    // time; the phone forgets in any case. `sessions` is null in builds that
    // no longer know the service.
    suspend fun leave(sessions: AccountSessions?): AccountLeft {
        val saved = hasSession()
        val told = saved && sessions != null &&
            withTimeoutOrNull(TELL_MS) { attempt { sessions.logout().remoteRevoked } } == true
        val session = attempt { if (sessions != null) sessions.forget() else vault.erase() } != null
        val phone = attempt { forgetPhone() } != null
        forgetGoogle()
        return AccountLeft(serverTold = !saved || told, forgotten = session && phone)
    }

    // Null when the phone's storage or the service refused.
    private suspend fun <T : Any> attempt(work: suspend () -> T): T? = try {
        work()
    } catch (_: SessionFailure) {
        null
    }
}

// `serverTold`: nobody is left waiting for a sign-out, also because nobody had
// entered. `forgotten`: nothing of the account is on the phone any more.
class AccountLeft(val serverTold: Boolean, val forgotten: Boolean)
