package vault.ui.account

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import vault.account.AccountSessions
import vault.account.DeviceSession
import vault.account.GoogleAnswer
import vault.account.GoogleEntry
import vault.account.SessionFailure
import vault.account.deleteAccount
import vault.account.devices
import vault.account.logout
import vault.account.profile
import vault.account.revokeDevice
import vault.ui.components.NoticeKind
import vault.ui.userErrorMessage

// What the account screen shows and does. It belongs to the process: Google's
// screen covers ours, and rotating the phone recreates the one below, which
// finds here what is running or how it ended. Used from the main thread.
@Stable
class AccountState internal constructor(
    private val sessions: AccountSessions,
    private val google: GoogleEntry,
    private val pages: AccountPages,
    private val scope: CoroutineScope,
) {
    var phase by mutableStateOf<AccountPhase>(AccountPhase.Opening)
        private set
    var phones by mutableStateOf<List<DeviceSession>?>(null)
        private set
    var work by mutableStateOf<AccountWork?>(null)
        private set
    private var news by mutableStateOf<AccountNews?>(null)
    private var visit by mutableStateOf<String?>(null)
    private var job: Job? = null

    // Something of the account is saved on this phone, even if unusable.
    var saved by mutableStateOf(false)
        private set

    // The phone in the hand, in the list of phones.
    val thisPhone = sessions.currentSession

    // `visit` names one opening of the screen. A recreated screen keeps its
    // name and what was being said; a new one starts by reading again.
    fun open(visit: String) {
        if (visit == this.visit) return
        this.visit = visit
        if (work == null) reload()
    }

    // What was said to an earlier visit is not said to the next one.
    fun newsFor(visit: String): AccountNews? = news.takeIf { visit == this.visit }

    fun reload() = run(AccountWork.OPENING) { if (sessions.hasSavedSession()) read() else out(null) }

    fun check() = run(AccountWork.CHECKING) { read() }

    fun enter() = run(AccountWork.ASKING_GOOGLE) {
        when (val answer = google.ask()) {
            is GoogleAnswer.Identity -> admit(answer)
            else -> news = googleNews(answer)
        }
    }

    private suspend fun admit(identity: GoogleAnswer.Identity) {
        work = AccountWork.ENTERING
        try {
            sessions.enter(identity)
        } catch (e: SessionFailure) {
            // Entered meanwhile: that session is the one to show.
            if (e.code != "already_connected") {
                if (e.code in UNREADABLE_CODES) phase = AccountPhase.Unreadable
                news = entryNews(e.code, pages)
                return
            }
        }
        phase = AccountPhase.In(null)
        read()
    }

    fun endAccess(phone: DeviceSession) = run(AccountWork.ENDING_ACCESS) {
        sessions.revokeDevice(phone.id)
        news = AccountNews(AccountStrings.accessEnded(phone.label), NoticeKind.SUCCESS)
        phones = sessions.devices()
    }

    fun signOut() = run(AccountWork.LEAVING) {
        val told = sessions.logout().remoteRevoked
        out(
            if (told) AccountNews(AccountStrings.signedOut, NoticeKind.SUCCESS)
            else AccountNews(AccountStrings.signedOutHereOnly, NoticeKind.WARNING),
        )
        google.forget()
    }

    fun delete() = run(AccountWork.DELETING) {
        sessions.deleteAccount()
        deleted()
    }

    // Without the server: for an access that cannot be used any more.
    fun forgetSaved() = run(AccountWork.LEAVING) {
        sessions.forget()
        out(AccountNews(AccountStrings.forgotten, NoticeKind.SUCCESS))
        google.forget()
    }

    // For the row in `Ajustes`. Reads the phone, never the network.
    suspend fun look() {
        saved = try {
            sessions.hasSavedSession()
        } catch (e: SessionFailure) {
            // A locked phone says nothing about what it keeps.
            e.code in UNREADABLE_CODES || saved
        }
    }

    // Everything on the phone is being erased: what was running does not
    // matter any more, and nothing of it may come back later.
    suspend fun stop() {
        job?.cancelAndJoin()
    }

    fun reset() {
        out(null)
        phase = AccountPhase.Opening
        saved = false
        visit = null
    }

    private suspend fun read() {
        val doubted = phase == AccountPhase.DeletionUnknown
        phase = AccountPhase.In(sessions.profile())
        // An account that still answers was not deleted.
        if (doubted) news = AccountNews(DeletionStrings.notDone, NoticeKind.WARNING)
        phones = sessions.devices()
    }

    private suspend fun deleted() {
        out(AccountNews(DeletionStrings.done, NoticeKind.SUCCESS))
        google.forget()
    }

    private fun out(news: AccountNews?) {
        phase = AccountPhase.Out
        phones = null
        this.news = news
    }

    private suspend fun failed(e: SessionFailure) {
        when (e.code) {
            // The deletion asked before did happen.
            "account_deleted" -> return deleted()
            "authentication_required", "sign_in_required" -> {
                out(null)
                phase = AccountPhase.Ended
                return
            }
            "deletion_unknown" -> {
                // The screen itself says it the first time.
                if (phase == AccountPhase.DeletionUnknown) news = sessionNews(e.code, pages)
                phase = AccountPhase.DeletionUnknown
                return
            }
        }
        if (e.code in UNREADABLE_CODES) phase = AccountPhase.Unreadable
        // Saved and not refused: the person is still in.
        else if (phase == AccountPhase.Opening && e.code != "storage_locked") phase = AccountPhase.In(null)
        news = sessionNews(e.code, pages)
    }

    private fun run(kind: AccountWork, block: suspend () -> Unit) {
        if (work != null) return
        work = kind
        news = null
        job = scope.launch {
            try {
                try {
                    block()
                } catch (e: SessionFailure) {
                    failed(e)
                }
                look()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                news = AccountNews(userErrorMessage(e), NoticeKind.ERROR)
            } finally {
                work = null
            }
        }
    }
}
