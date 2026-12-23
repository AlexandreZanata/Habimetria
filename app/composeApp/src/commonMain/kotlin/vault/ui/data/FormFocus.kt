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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// Two lines of short answers, or one button with a longer text.
private val AnswersHeight = 128.dp

// Takes the user to one place of the form, once. The state is saved with
// the screen, so rotating the phone does not jump back to it.
@Stable
internal class FormFocus(state: MutableState<String?>) {
    var target by state
    var last by mutableStateOf<String?>(null)
}

// `byTap` marks what is answered with a tap: ready answers below a field, a
// choice, a file or a tick. The keyboard closes instead of covering it.
@Composable
internal fun Modifier.focusTarget(focus: FormFocus, key: String, byTap: Boolean = false): Modifier {
    val view = remember { BringIntoViewRequester() }
    val field = remember { FocusRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val answersHeight = with(LocalDensity.current) { AnswersHeight.toPx() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(focus.target) {
        if (focus.target != key) return@LaunchedEffect
        // Its section may have just opened: wait until it has a place.
        withFrameNanos {}
        withFrameNanos {}
        if (byTap) {
            focusManager.clearFocus()
            view.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + answersHeight))
        } else {
            view.bringIntoView()
            field.requestFocus()
        }
        focus.last = key
        focus.target = null
    }
    return bringIntoViewRequester(view).focusRequester(field).onSizeChanged { size = it }
}
