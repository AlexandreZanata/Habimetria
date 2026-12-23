package vault.ui.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.local.JourneyStartRequest
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.userErrorMessage

// The single write that ends the wizard. It belongs to the process, not to
// the screen: rotating the phone meanwhile neither cancels it nor offers
// the button again, so one wizard creates one Inspection. Main thread only.
internal object JourneyCreation {
    var running by mutableStateOf(false)
        private set
    private var failure by mutableStateOf<Pair<JourneyStartRequest, String>?>(null)

    // Belongs to the answers that failed; changing them clears it.
    fun error(request: JourneyStartRequest?): String? = failure?.takeIf { it.first == request }?.second

    fun start(container: AppContainer, request: JourneyStartRequest) {
        // After success the wizard is no longer the current route, which
        // refuses a tap that was already on its way.
        if (running || container.navigator.current !is Route.NewInspection) return
        running = true
        failure = null
        container.scope.launch {
            try {
                val started = withContext(Dispatchers.Default) { container.session.starter.start(request) }
                container.navigator.navigate(Route.Rooms(started.inspectionId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = request to StartStrings.notCreated(userErrorMessage(e))
            } finally {
                running = false
            }
        }
    }
}
