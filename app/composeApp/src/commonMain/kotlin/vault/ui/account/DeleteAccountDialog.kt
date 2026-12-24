package vault.ui.account

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.SupportingText

// Asked once: what is erased, what stays and for how long, and what the
// account never had.
@Composable
internal fun DeleteAccountDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = ConfirmDialog(
    title = DeletionStrings.title,
    confirmLabel = DeletionStrings.delete,
    destructive = true,
    onDismiss = onDismiss,
    onConfirm = { onDismiss(); onConfirm() },
) {
    BodyText(DeletionStrings.erased)
    BodyText(DeletionStrings.notTouched)
    Text(DeletionStrings.staysTitle, style = MaterialTheme.typography.titleSmall)
    SupportingText(DeletionStrings.stays)
}
