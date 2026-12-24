package vault.ui.start

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.SecondaryButton
import vault.ui.components.VaultSheet
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner

// Names a new Room or renames one. `existing` holds the names already in
// use and may include `initial`. The sheet closes by itself when
// `onConfirm` returns; when it throws, the text stays and the reason shows.
@Composable
fun RoomNameSheet(
    title: String,
    initial: String,
    confirmLabel: String,
    existing: List<String>,
    onConfirm: suspend (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val problem = roomNameProblem(name, namesExcept(initial, existing))
    val confirm = {
        tried = true
        if (problem == null) {
            action.run {
                onConfirm(name.trim())
                onDismiss()
            }
        }
    }
    VaultSheet(title, onDismiss, busy = action.busy) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        VaultTextField(
            value = name,
            onValueChange = { name = it },
            label = RoomStrings.nameLabel,
            modifier = Modifier.focusRequester(focus),
            helper = RoomStrings.nameExample,
            // A name in use is said while typing; an empty field only after a try.
            error = problem?.takeIf { tried || it != RoomNameProblem.Empty }?.let(RoomStrings::problem),
            enabled = !action.busy,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { confirm() }),
        )
        if (problem is RoomNameProblem.Taken) {
            SecondaryButton(RoomStrings.use(problem.free), { name = problem.free })
        }
        ErrorNotice(action.error)
        PrimaryButton(confirmLabel, { confirm() }, enabled = !action.busy)
    }
}
