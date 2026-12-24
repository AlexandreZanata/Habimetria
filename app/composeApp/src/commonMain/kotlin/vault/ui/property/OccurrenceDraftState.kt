package vault.ui.property

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vault.ui.AppContainer

private const val TYPING_PAUSE_MS = 300L

private val draftSaver = Saver<OccurrenceDraft, String>(save = { it.encoded() }, restore = { OccurrenceDraft.decoded(it) })

// The text of the form, written to disk while typing and once more when
// the screen goes away. `stored` is only the starting value.
@Composable
internal fun rememberOccurrenceDraft(container: AppContainer, propertyId: String, stored: OccurrenceDraft): MutableState<OccurrenceDraft> {
    val drafts = remember(container) { container.occurrenceDrafts() }
    val state = rememberSaveable(propertyId, stateSaver = draftSaver) { mutableStateOf(stored) }
    LaunchedEffect(state.value) {
        delay(TYPING_PAUSE_MS)
        launch(Dispatchers.Default) { drafts.keep(propertyId, state.value) }
    }
    DisposableEffect(propertyId) {
        onDispose { container.scope.launch(Dispatchers.Default) { drafts.keep(propertyId, state.value) } }
    }
    return state
}

// The text is still on screen or in the saved state, so a full disk here
// is not worth interrupting anyone; saving the problem itself will say it.
// An empty draft removes the file: what was done with the text is already
// done, and a file that resists must not make it look like it failed.
internal suspend fun OccurrenceDrafts.keep(propertyId: String, draft: OccurrenceDraft) {
    try {
        save(propertyId, draft)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return
    }
}
