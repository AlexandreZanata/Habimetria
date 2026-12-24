package vault.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.ui.AppContainer
import vault.ui.account.DeletionStrings
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.CheckRow
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.drive.DriveSettingsStrings
import vault.ui.shell.LocalMessenger

// The tick is a second, separate decision: one stray tap erases nothing.
@Composable
internal fun EraseAllDialog(container: AppContainer, onDismiss: () -> Unit) {
    var understood by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    val inDrive = container.drive?.settings?.collectAsState()?.value?.connected == true
    val inAccount by produceState(false) { value = container.accountTraces?.hasSession() == true }
    ConfirmDialog(
        title = PrivacyStrings.confirmTitle,
        confirmLabel = PrivacyStrings.confirm,
        destructive = true,
        busy = action.busy,
        confirmEnabled = understood,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                container.eraseAllData { erased ->
                    val text = erasedText(erased)
                    if (erased.complete) messenger.show(text) else action.error = text
                }
            }
        },
    ) {
        BodyText(PrivacyStrings.confirmBody)
        SupportingText(PrivacyStrings.confirmCopies)
        if (inDrive) SupportingText("${DriveSettingsStrings.eraseDisconnects} ${DriveSettingsStrings.staysThere}")
        container.account?.takeIf { inAccount }?.let { SupportingText(DeletionStrings.eraseKeepsAccount(it.pages.deletion)) }
        CheckRow(PrivacyStrings.understood, understood, { understood = it }, enabled = !action.busy)
        if (action.busy) BusyStatus(PrivacyStrings.erasing)
        ErrorNotice(action.error)
    }
}

// One message for everything: how it ended here, and who could not be told.
// Also when something resisted, because a second try no longer knows it.
internal fun erasedText(erased: Erased): String = listOfNotNull(
    if (erased.complete) PrivacyStrings.erased else PrivacyStrings.incomplete,
    PrivacyStrings.googleNotTold.takeIf { !erased.googleTold },
    DeletionStrings.serverNotTold.takeIf { !erased.serverTold },
).joinToString(" ")
