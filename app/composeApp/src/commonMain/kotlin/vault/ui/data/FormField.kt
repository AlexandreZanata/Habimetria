package vault.ui.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.VisualTransformation
import vault.local.BRAZIL_STATES
import vault.local.validCpf
import vault.ui.components.ChoiceField
import vault.ui.components.DateField
import vault.ui.components.VaultTextField

// One field of either form. It decides which input to draw and when a
// problem is worth showing; `asked` means the user wants to see what is
// missing.
@Composable
internal fun FormField(
    style: InputStyle,
    label: String,
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    problem: FieldProblem? = null,
    asked: Boolean = false,
) {
    when (style) {
        InputStyle.DATE ->
            DateField(text, onChange, label, modifier, error = visibleProblem(problem, focused = false, asked), clearable = true)
        InputStyle.STATE -> ChoiceField(
            value = text.ifBlank { null },
            options = BRAZIL_STATES.toList(),
            optionLabel = { it },
            onValueChange = { onChange(it.orEmpty()) },
            label = label,
            modifier = modifier,
            error = visibleProblem(problem, focused = false, asked),
        )
        else -> TypedField(style, label, text, onChange, modifier, problem, asked)
    }
}

@Composable
private fun TypedField(
    style: InputStyle,
    label: String,
    text: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    problem: FieldProblem?,
    asked: Boolean,
) {
    var focused by remember { mutableStateOf(false) }
    var visited by rememberSaveable { mutableStateOf(false) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    val typed = when (style) {
        InputStyle.CPF -> cpfDigits(text)
        InputStyle.PHONE -> phoneToType(text)
        else -> text
    }
    // A complete CPF is covered; while it is being typed it has to be read.
    val concealed = style == InputStyle.CPF && !revealed && validCpf(typed)
    VaultTextField(
        value = typed,
        onValueChange = { onChange(if (style == InputStyle.CPF) cpfDigits(it) else it) },
        label = label,
        modifier = modifier.onFocusChanged {
            if (focused && !it.isFocused) visited = true
            focused = it.isFocused
        },
        error = visibleProblem(problem, focused, asked || visited),
        singleLine = style.singleLine,
        minLines = style.minLines,
        trailing = if (style == InputStyle.CPF && typed.isNotEmpty()) {
            { RevealButton(revealed, onClick = { revealed = !revealed }) }
        } else {
            null
        },
        keyboardOptions = style.keyboardOptions,
        visualTransformation = when (style) {
            InputStyle.CPF -> cpfMask(concealed)
            InputStyle.PHONE -> phoneMask(typed) ?: VisualTransformation.None
            else -> VisualTransformation.None
        },
    )
}

@Composable
private fun RevealButton(revealed: Boolean, onClick: () -> Unit) = IconButton(onClick) {
    if (revealed) {
        Icon(Icons.Outlined.VisibilityOff, FormStrings.hideCpf)
    } else {
        Icon(Icons.Outlined.Visibility, FormStrings.showCpf)
    }
}
