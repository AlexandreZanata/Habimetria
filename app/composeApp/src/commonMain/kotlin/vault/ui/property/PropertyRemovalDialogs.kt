package vault.ui.property

import androidx.compose.runtime.Composable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.db.LocalProperty
import vault.local.db.PropertyDeleteOutcome
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger

@Composable
internal fun ArchivePropertyDialog(container: AppContainer, property: LocalProperty, onDismiss: () -> Unit, onArchived: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = PropertyStrings.archiveTitle,
        confirmLabel = PropertyStrings.archiveConfirm,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                container.session.archiveProperty(property.id)
                onDismiss()
                onArchived()
                messenger.show(PropertyStrings.archivedDone)
            }
        },
    ) {
        BodyText(property.nickname.ifBlank { property.address })
        SupportingText(PropertyStrings.archiveBody)
        ErrorNotice(action.error)
    }
}

// Only for a Property without history. The rule is checked again while
// deleting, so a record created meanwhile is never lost.
@Composable
internal fun DeletePropertyDialog(container: AppContainer, property: LocalProperty, onDismiss: () -> Unit, onRefused: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = PropertyStrings.deleteTitle,
        confirmLabel = PropertyStrings.delete,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                val outcome = withContext(Dispatchers.Default) {
                    container.session.propertyRemoval.deleteEmpty(property.id).also {
                        if (it !is PropertyDeleteOutcome.Blocked) container.occurrenceDrafts().keep(property.id, OccurrenceDraft())
                    }
                }
                onDismiss()
                if (outcome is PropertyDeleteOutcome.Blocked) {
                    messenger.show(PropertyStrings.deleteRefused)
                    onRefused()
                } else {
                    // Already missing means a second tap: the result is the same.
                    messenger.show(PropertyStrings.deletedDone)
                    container.navigator.forgetProperty(property.id)
                }
            }
        },
    ) {
        BodyText(property.nickname.ifBlank { property.address })
        SupportingText(PropertyStrings.deleteBody)
        ErrorNotice(action.error)
    }
}
