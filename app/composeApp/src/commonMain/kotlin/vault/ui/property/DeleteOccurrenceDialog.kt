package vault.ui.property

import androidx.compose.runtime.Composable
import vault.local.OccurrenceRow
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger

// Removes one problem noticed later, with its photos. Nothing that was
// concluded depends on it.
@Composable
internal fun DeleteOccurrenceDialog(container: AppContainer, row: OccurrenceRow, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = OccurrenceStrings.deleteTitle,
        confirmLabel = OccurrenceStrings.delete,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                container.session.occurrenceRemoval.delete(row.id)
                onDismiss()
                onDeleted()
                messenger.show(OccurrenceStrings.deleted)
            }
        },
    ) {
        BodyText(row.title)
        SupportingText(OccurrenceStrings.deleteBody(row.attachments.size))
        if (action.busy) BusyStatus(OccurrenceStrings.deleting)
        ErrorNotice(action.error)
    }
}
