package vault.ui.data

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

// Takes the user to one place of the form, once. The state is saved with
// the screen, so rotating the phone does not jump back to it.
@Stable
internal class FormFocus(state: MutableState<String?>) {
    var target by state
    var last by mutableStateOf<String?>(null)
}

@Composable
internal fun Modifier.focusTarget(focus: FormFocus, key: String): Modifier {
    val view = remember { BringIntoViewRequester() }
    val field = remember { FocusRequester() }
    LaunchedEffect(focus.target) {
        if (focus.target != key) return@LaunchedEffect
        // Its section may have just opened: wait until it has a place.
        withFrameNanos {}
        withFrameNanos {}
        view.bringIntoView()
        field.requestFocus()
        focus.last = key
        focus.target = null
    }
    return bringIntoViewRequester(view).focusRequester(field)
}
