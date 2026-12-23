package vault.ui.drive

import androidx.compose.runtime.Composable
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.SupportingText

// Says what stops and what stays in the Drive before giving the permission
// back.
@Composable
internal fun DisconnectDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = ConfirmDialog(
    title = DriveSettingsStrings.disconnectTitle,
    confirmLabel = DriveSettingsStrings.disconnect,
    destructive = true,
    onDismiss = onDismiss,
    onConfirm = { onDismiss(); onConfirm() },
) {
    BodyText(DriveSettingsStrings.staysThere)
    SupportingText(DriveSettingsStrings.disconnectAgain)
}
