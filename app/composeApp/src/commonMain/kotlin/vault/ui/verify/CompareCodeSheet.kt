package vault.ui.verify

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.TrustStore
import vault.ui.components.BodyText
import vault.ui.components.ErrorNotice
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.VaultSheet
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger

private const val MAX_NAME = 80

// The code on screen is the whole point: the user reads it to the other
// person before giving it a name.
@Composable
internal fun CompareCodeSheet(
    trust: TrustStore,
    keyId: String,
    suggestedName: String,
    ofDevice: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    var name by rememberSaveable(keyId) { mutableStateOf(suggestedName.take(MAX_NAME)) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    VaultSheet(IssuerStrings.compareTitle, onDismiss) {
        BodyText(if (ofDevice) IssuerStrings.compareDevice else IssuerStrings.compareSigner)
        PanelCard {
            SelectionContainer { Text(deviceCode(keyId), style = MaterialTheme.typography.titleMedium) }
        }
        VaultTextField(
            name, { name = it.take(MAX_NAME) }, IssuerStrings.nameLabel,
            helper = IssuerStrings.nameExample,
            enabled = !action.busy,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        )
        ErrorNotice(action.error)
        PrimaryButton(IssuerStrings.compareConfirm, enabled = name.isNotBlank() && !action.busy, onClick = {
            action.run {
                withContext(Dispatchers.Default) { trust.trust(keyId, name.trim()) }
                onSaved()
                onDismiss()
                messenger.show(IssuerStrings.saved)
            }
        })
    }
}
