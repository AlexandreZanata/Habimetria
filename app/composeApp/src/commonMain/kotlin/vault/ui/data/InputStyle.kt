package vault.ui.data

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

private const val LONG_TEXT_LINES = 3

// How a value is typed: keyboard, capital letters and room for lines.
internal enum class InputStyle(
    val singleLine: Boolean = true,
    val minLines: Int = 1,
    private val capitals: KeyboardCapitalization = KeyboardCapitalization.None,
    private val keyboard: KeyboardType = KeyboardType.Text,
) {
    NAME(capitals = KeyboardCapitalization.Words),
    TITLE(capitals = KeyboardCapitalization.Sentences),
    PEOPLE(singleLine = false, capitals = KeyboardCapitalization.Words),
    SENTENCE(singleLine = false, capitals = KeyboardCapitalization.Sentences),
    LONG(singleLine = false, minLines = LONG_TEXT_LINES, capitals = KeyboardCapitalization.Sentences),
    CODE(capitals = KeyboardCapitalization.Characters),
    EMAIL(keyboard = KeyboardType.Email),
    PHONE(keyboard = KeyboardType.Phone),
    CPF(keyboard = KeyboardType.Number),
    DATE,
    STATE,
    ;

    val keyboardOptions: KeyboardOptions
        get() = KeyboardOptions(
            capitalization = capitals,
            keyboardType = keyboard,
            // Enter starts a new line in a long text and moves on elsewhere.
            imeAction = if (this == LONG) ImeAction.Default else ImeAction.Next,
        )
}
