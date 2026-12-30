package vault.ui.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import vault.account.AccountSessions
import vault.drive.DriveExport
import vault.local.FinishState
import vault.local.LocalStoreException
import vault.local.STATUS_SEALED
import vault.local.ThemeMode
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.account.AccountTraces
import vault.ui.drive.DriveRequests
import vault.ui.drive.leaveBeforeErasing

private const val RECENT = 200

// Who does not know yet that this phone was erased. `complete` is false when
// something resisted and is still on the phone.
internal data class Erased(val googleTold: Boolean, val serverTold: Boolean, val complete: Boolean)

// Erases what is stored and then what this process still remembers, ending
// on an empty start screen. Runs in the application scope: rotating the
// phone must not leave a half-reset app. When something resisted, the user
// stays where it can be asked again.
internal suspend fun AppContainer.eraseAllData(onErased: (Erased) -> Unit) = scope.async {
    account?.state?.stop()
    val erased = try {
        DriveRequests.whileErasing {
            withContext(Dispatchers.Default) {
                stopReports()
                eraseTelling(drive, accountTraces, account?.sessions) { session.eraseEverything.eraseAll() }
            }
        }
    } finally {
        account?.state?.reset()
    }
    if (erased.complete) {
        // Only in memory: the saved choice went with the files.
        theme.mode.value = ThemeMode.default
        capture.acknowledge()
        startup.dismissNews()
        navigator.restore(listOf(Route.Home))
    }
    onErased(erased)
}.await()

// The Google permission is given back and the account is left first, while
// the app still knows it has them. Neither is a reason to keep the rest.
internal suspend fun eraseTelling(
    drive: DriveExport?,
    traces: AccountTraces?,
    sessions: AccountSessions?,
    eraseStored: suspend () -> Unit,
): Erased {
    val googleTold = drive.leaveBeforeErasing()
    val left = traces?.leave(sessions)
    val storedErased = try {
        eraseStored()
        true
    } catch (_: LocalStoreException) {
        false
    }
    return Erased(googleTold, serverTold = left?.serverTold != false, complete = storedErased && left?.forgotten != false)
}

// A PDF being written holds the files until its last page, and nobody
// will read it.
private suspend fun AppContainer.stopReports() = session.cards.cards(STATUS_SEALED, limit = RECENT)
    .map { it.inspection.id }
    .filter { finishing.state(it).value is FinishState.Running }
    .forEach(finishing::cancel)
