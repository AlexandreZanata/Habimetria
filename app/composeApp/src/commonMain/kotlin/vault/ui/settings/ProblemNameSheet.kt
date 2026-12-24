package vault.ui.settings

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
import vault.local.MAX_PROBLEM_LABEL
import vault.ui.Strings
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.VaultSheet
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner

// Two types with one name could not be told apart when choosing.
internal fun problemNameError(name: String, existing: List<String>): String? {
    val clean = name.trim()
    return when {
        clean.isEmpty() -> SettingsStrings.problemMissing
        existing.any { it.equals(clean, ignoreCase = true) } -> SettingsStrings.problemTaken
        else -> null
    }
}

// Names a new problem type. Closes when saved; a failure keeps the text.
@Composable
internal fun ProblemNameSheet(existing: List<String>, onConfirm: suspend (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val error = problemNameError(name, existing)
    val confirm = {
        tried = true
        if (error == null) {
            action.run {
                onConfirm(name.trim())
                onDismiss()
            }
        }
    }
    VaultSheet(SettingsStrings.addProblem, onDismiss, busy = action.busy) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        VaultTextField(
            name, { name = it.take(MAX_PROBLEM_LABEL) }, SettingsStrings.problemName,
            Modifier.focusRequester(focus),
            helper = SettingsStrings.problemExample,
            // A name in use is said while typing; an empty one after a try.
            error = error?.takeIf { tried || name.isNotBlank() },
            enabled = !action.busy,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { confirm() }),
        )
        ErrorNotice(action.error)
        PrimaryButton(Strings.add, confirm, enabled = !action.busy)
    }
}
