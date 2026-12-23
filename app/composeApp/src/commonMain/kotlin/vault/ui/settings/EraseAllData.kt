package vault.ui.settings

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import vault.local.FinishState
import vault.local.STATUS_SEALED
import vault.local.ThemeMode
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.drive.leaveBeforeErasing

private const val RECENT = 200

// Erases what is stored and then what this process still remembers, ending
// on an empty start screen. Runs in the application scope: rotating the
// phone must not leave a half-reset app. Throws when a file resisted. The
// Google permission is given back first, while the app still knows it has
// one; `googleTold` is false when that did not work.
internal suspend fun AppContainer.eraseAllData(onErased: (googleTold: Boolean) -> Unit) = scope.async {
    val googleTold = withContext(Dispatchers.Default) {
        stopReports()
        val told = drive.leaveBeforeErasing()
        session.eraseEverything.eraseAll()
        told
    }
    // Only in memory: the saved choice went with the files.
    theme.mode.value = ThemeMode.SYSTEM
    capture.acknowledge()
    startup.dismissNews()
    navigator.restore(listOf(Route.Home))
    onErased(googleTold)
}.await()

// A PDF being written holds the files until its last page, and nobody
// will read it.
private suspend fun AppContainer.stopReports() = session.cards.cards(STATUS_SEALED, limit = RECENT)
    .map { it.inspection.id }
    .filter { finishing.state(it).value is FinishState.Running }
    .forEach(finishing::cancel)
