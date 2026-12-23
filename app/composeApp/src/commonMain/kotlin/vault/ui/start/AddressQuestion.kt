package vault.ui.start

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import vault.local.BRAZIL_STATES
import vault.ui.Strings
import vault.ui.components.ChoiceField
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.VaultTextField

private val typedFields = AddressField.entries - AddressField.STATE
private val states = BRAZIL_STATES.sorted()

// A new address. The button always answers: with something missing it
// shows what and goes there, instead of staying gray without a reason.
@Composable
internal fun AddressQuestion(
    form: AddressForm,
    title: String,
    busy: Boolean,
    error: String?,
    onChange: ((AddressForm) -> AddressForm) -> Unit,
    onContinue: () -> Unit,
) {
    val focus = remember { typedFields.associateWith { FocusRequester() } }
    val submit: () -> Unit = {
        val first = form.invalid().firstOrNull()
        if (first == null) {
            onContinue()
        } else {
            onChange(AddressForm::checkAll)
            focus.getValue(first).requestFocus()
        }
    }
    ScrollScreen(
        footer = {
            if (form.shownProblems().isNotEmpty()) {
                SupportingText(AddressStrings.incomplete, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            ErrorNotice(error)
            PrimaryButton(Strings.continueAction, submit, enabled = !busy)
        },
    ) {
        ScreenHeading(title, AddressStrings.body)
        typedFields.forEachIndexed { index, field ->
            val next = typedFields.getOrNull(index + 1)
            AddressTextField(
                form = form,
                field = field,
                onChange = onChange,
                keyboardActions = KeyboardActions(
                    onNext = { if (next != null) focus.getValue(next).requestFocus() },
                    onDone = { submit() },
                ),
                last = next == null,
                modifier = Modifier.focusRequester(focus.getValue(field)),
            )
        }
        ChoiceField(
            value = form.state.ifEmpty { null },
            options = states,
            optionLabel = { it },
            onValueChange = { picked -> onChange { it.with(AddressField.STATE, picked.orEmpty()) } },
            label = AddressStrings.label(AddressField.STATE),
        )
    }
}

@Composable
private fun AddressTextField(
    form: AddressForm,
    field: AddressField,
    onChange: ((AddressForm) -> AddressForm) -> Unit,
    keyboardActions: KeyboardActions,
    last: Boolean,
    modifier: Modifier,
) {
    val visited = remember { booleanArrayOf(false) }
    VaultTextField(
        value = form[field],
        onValueChange = { text -> onChange { it.with(field, text) } },
        label = AddressStrings.label(field),
        // Leaving a field is what makes its message fair to show.
        modifier = modifier.onFocusChanged { state ->
            if (visited[0] && !state.isFocused) onChange { it.check(field) }
            visited[0] = state.isFocused
        },
        helper = when (field) {
            AddressField.NUMBER -> AddressStrings.numberHelper
            AddressField.CITY -> AddressStrings.cityHelper
            else -> null
        },
        error = if (field in form.shownProblems()) AddressStrings.problem(field) else null,
        trailing = if (field == AddressField.NUMBER && form.number.isEmpty()) {
            { NoNumberButton { onChange { it.with(field, AddressStrings.noNumber) } } }
        } else {
            null
        },
        keyboardOptions = keyboardFor(field, last),
        keyboardActions = keyboardActions,
    )
}

// Letters stay available for the number: "120 A", "KM 12" and "S/N" exist.
private fun keyboardFor(field: AddressField, last: Boolean) = KeyboardOptions(
    capitalization = if (field == AddressField.NUMBER) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
    autoCorrectEnabled = if (field == AddressField.NUMBER) false else null,
    imeAction = if (last) ImeAction.Done else ImeAction.Next,
)

@Composable
private fun NoNumberButton(onClick: () -> Unit) = SecondaryButton(
    AddressStrings.noNumber, onClick,
    Modifier.semantics { contentDescription = AddressStrings.noNumberAction },
)
