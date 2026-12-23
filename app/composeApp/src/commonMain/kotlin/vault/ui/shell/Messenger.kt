package vault.ui.shell

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Short confirmations that must survive leaving the screen, with an
// optional way to undo. A new message replaces the one on screen, and one
// that takes time to read or offers an action stays longer.
class Messenger(internal val host: SnackbarHostState, private val scope: CoroutineScope) {
    fun show(text: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
        host.currentSnackbarData?.dismiss()
        scope.launch {
            val result = host.showSnackbar(text, actionLabel, duration = messageDuration(text, actionLabel))
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }
}

private const val LONG_TEXT = 60

internal fun messageDuration(text: String, actionLabel: String?): SnackbarDuration =
    if (actionLabel != null || text.length > LONG_TEXT) SnackbarDuration.Long else SnackbarDuration.Short

val LocalMessenger = staticCompositionLocalOf<Messenger> { error("Messenger not provided") }
