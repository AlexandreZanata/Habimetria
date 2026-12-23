package vault.ui.property

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.MAX_NICKNAME
import vault.local.db.LocalProperty
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.QuietButton
import vault.ui.components.SupportingText
import vault.ui.components.VaultSheet
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner
import vault.ui.start.AddressField
import vault.ui.start.AddressForm
import vault.ui.start.AddressStrings

private val shownFields = listOf(AddressField.STREET, AddressField.NUMBER, AddressField.COMPLEMENT, AddressField.NEIGHBORHOOD)

// The name followed by shownFields, the shape in which typed text is kept
// across rotation and process death.
internal fun LocalProperty.formTexts(): List<String> = listOf(nickname, street, number, complement.orEmpty(), neighborhood)

private fun addressOf(texts: List<String>): AddressForm =
    shownFields.foldIndexed(AddressForm()) { index, form, field -> form.with(field, texts[index + 1]) }

// Changes what the app calls this Property and where it is. Closing the
// sheet keeps what was typed until it is saved or discarded.
@Composable
internal fun PropertyDataSheet(
    container: AppContainer,
    property: LocalProperty,
    texts: List<String>,
    unsaved: Boolean,
    hasConcluded: Boolean,
    onTyped: (List<String>?) -> Unit,
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val action = rememberActionRunner()
    var tried by rememberSaveable { mutableStateOf(false) }
    val address = addressOf(texts)
    val invalid = address.invalid()
    fun type(index: Int, text: String) = onTyped(texts.mapIndexed { at, old -> if (at == index) text else old })

    VaultSheet(PropertyStrings.dataTitle, onDismiss, busy = action.busy) {
        if (hasConcluded) SupportingText(PropertyStrings.concludedKeepAddress)
        VaultTextField(
            texts.first(), { type(0, it.take(MAX_NICKNAME)) }, PropertyStrings.nickname,
            helper = PropertyStrings.nicknameExample,
            enabled = !action.busy,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        shownFields.forEachIndexed { index, field ->
            VaultTextField(
                address[field], { type(index + 1, it) }, AddressStrings.label(field),
                helper = if (field == AddressField.NUMBER) AddressStrings.numberHelper else null,
                error = if (tried && field in invalid) AddressStrings.problem(field) else null,
                enabled = !action.busy,
                keyboardOptions = KeyboardOptions(
                    KeyboardCapitalization.Words,
                    imeAction = if (field == shownFields.last()) ImeAction.Done else ImeAction.Next,
                ),
            )
        }
        ErrorNotice(action.error)
        PrimaryButton(
            if (action.busy) Strings.saving else Strings.save,
            {
                tried = true
                if (invalid.isEmpty()) {
                    action.run {
                        val parts = address.parts()
                        withContext(Dispatchers.Default) {
                            container.session.repository.updatePropertyDetails(
                                property.id, texts.first(), parts.street, parts.number,
                                parts.complement.ifEmpty { null }, parts.neighborhood,
                            )
                        }
                        onSaved()
                    }
                }
            },
            enabled = !action.busy,
        )
        if (unsaved) {
            QuietButton(
                PropertyStrings.discard,
                {
                    onTyped(null)
                    onDismiss()
                },
                enabled = !action.busy,
            )
        }
    }
}
