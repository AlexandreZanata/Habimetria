package vault.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.local.LocalSession
import vault.local.RecoveredPhoto
import vault.local.SessionStartup
import vault.nav.VaultNavigator
import vault.nav.progressOf
import vault.nav.validatedTrail
import vault.ui.home.HomeStrings

sealed interface StartupState {
    data object Starting : StartupState
    data object Ready : StartupState
    data object Failed : StartupState
}

// What the user should know after opening the app. Nothing here blocks.
data class StartupNews(val report: SessionStartup, val recovered: List<RecoveredPhoto>) {
    val isEmpty: Boolean
        get() = recovered.isEmpty() && report.migrationError == null && report.missingPhotos.isEmpty()
}

// Opens the app once per process: checks the stored data, brings back a
// photo interrupted by the system, then restores where the user was. The
// first screen appears only after that, so it can never be replaced under
// the user's finger. A failure is shown with a retry, never as an empty app.
class AppStartup(
    private val session: LocalSession,
    private val navigator: VaultNavigator,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<StartupState>(StartupState.Starting)
    val state: StateFlow<StartupState> = _state.asStateFlow()
    private val _news = MutableStateFlow<StartupNews?>(null)
    val news: StateFlow<StartupNews?> = _news.asStateFlow()

    // What the full erase left for the person to do. Nothing else remembers it.
    private val _untold = MutableStateFlow<String?>(null)
    val untold: StateFlow<String?> = _untold.asStateFlow()
    private var started = false

    // keepWizard: the platform is restoring the answers typed before the
    // process died, so the unfinished question can be shown again.
    fun start(keepWizard: Boolean = false) {
        if (started) return
        started = true
        scope.launch { open(keepWizard) }
    }

    fun retry() {
        _state.value = StartupState.Starting
        scope.launch { open(keepWizard = false) }
    }

    fun dismissNews() {
        _news.value = null
    }

    fun tellAfterErase(text: String) {
        _untold.value = text
    }

    fun dismissUntold() {
        _untold.value = null
    }

    // Announced once, on whatever screen was restored.
    fun takeRecovered(): String? {
        val current = _news.value ?: return null
        _news.value = current.copy(recovered = emptyList()).takeUnless { it.isEmpty }
        return HomeStrings.recovered(current.recovered)
    }

    private suspend fun open(keepWizard: Boolean) {
        try {
            val (report, recovered, trail) = withContext(Dispatchers.Default) {
                Triple(session.startup(), session.intake.recover(), validatedTrail(session, keepWizard))
            }
            navigator.restore(trail)
            _news.value = StartupNews(report, recovered).takeUnless { it.isEmpty }
            _state.value = StartupState.Ready
            scope.launch { rememberPlace() }
            withContext(Dispatchers.Default) { session.sweepOrphans(report) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (_state.value != StartupState.Ready) _state.value = StartupState.Failed
        }
    }

    private suspend fun rememberPlace() {
        navigator.stack.collect { stack ->
            withContext(Dispatchers.Default) {
                try {
                    session.navigation.save(progressOf(stack))
                } catch (_: Exception) {
                    // Losing the place is not worth interrupting anyone.
                }
            }
        }
    }
}
