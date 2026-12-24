package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.SecondaryButton

// Erases the saved access without the server. Only for an access that does
// not work any more: `Sair da conta` is the normal way.
@Composable
internal fun ForgetAccess(state: AccountState) {
    var asking by rememberSaveable { mutableStateOf(false) }
    SecondaryButton(AccountStrings.forget, { asking = true }, enabled = state.work == null, destructive = true)
    if (asking) {
        ConfirmDialog(
            title = AccountStrings.forgetTitle,
            confirmLabel = AccountStrings.forgetConfirm,
            destructive = true,
            onDismiss = { asking = false },
            onConfirm = {
                asking = false
                state.forgetSaved()
            },
        ) { BodyText(AccountStrings.forgetBody) }
    }
}
