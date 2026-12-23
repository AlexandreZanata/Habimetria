package vault.ui.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.launch
import vault.nav.Route
import vault.ui.AppContainer

// Keeps an open form safe: stores it when the app goes to the background
// and when its screen goes away, and lets it go once it is closed. Only a
// closed form reports what could not be kept, through `onClosed`.
@Composable
internal fun <F : SavedForm> KeepForm(
    container: AppContainer,
    forms: OpenForms<F>,
    id: String,
    form: F,
    isOpen: (Route) -> Boolean,
    onClosed: (stored: Boolean) -> Unit,
) {
    val closed by rememberUpdatedState(onClosed)
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { form.save.flushLater() }
    DisposableEffect(form) {
        onDispose {
            container.scope.launch {
                val stored = form.save.flush()
                // Still in the stack: the phone was only rotated.
                if (container.navigator.stack.value.any(isOpen) || forms.current(id) !== form) return@launch
                if (stored) forms.forget(id)
                closed(stored)
            }
        }
    }
}

// Refused text lives only on screen; this copy survives the process.
@Composable
internal fun KeepPending(draft: FormDraft<*, *>) {
    var saved by rememberSaveable { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(draft) {
        draft.restorePending(saved)
        snapshotFlow { draft.pendingAsText() }.collect { saved = it }
    }
}
