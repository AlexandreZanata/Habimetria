package vault.ui.inspection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import vault.local.FinishState
import vault.local.InspectionCard
import vault.local.STATUS_SEALED
import vault.local.db.InspectionDeleteOutcome
import vault.local.db.InspectionRemovalPlan
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.drive.DriveSettingsStrings
import vault.ui.drive.holdsCopyOf
import vault.ui.shell.LocalMessenger

// Removes one Inspection after saying exactly what goes with it. The
// screens of the removed Inspection leave the stack by themselves.
@Composable
fun DeleteInspectionDialog(
    container: AppContainer,
    card: InspectionCard,
    onDismiss: () -> Unit,
    onDeleted: () -> Unit = {},
) {
    val id = card.inspection.id
    val plan = rememberLoader(id) { container.session.inspectionRemoval.eligibility(id) }
    val inDrive = rememberLoader(id) { container.drive.holdsCopyOf(id) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    val finishing by remember(id) { container.finishing.state(id) }.collectAsState()
    val writingPdf = finishing is FinishState.Running
    val blocked = plan.value is InspectionRemovalPlan.Blocked
    ConfirmDialog(
        title = InspectionStrings.deleteTitle,
        confirmLabel = InspectionStrings.deleteAction,
        destructive = true,
        busy = action.busy,
        confirmEnabled = plan.value != null && !blocked && !writingPdf,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                val outcome = container.deleteInspection(id) {
                    onDismiss()
                    onDeleted()
                    messenger.show(InspectionStrings.deleted)
                }
                if (outcome is InspectionDeleteOutcome.Blocked) plan.reload()
            }
        },
    ) {
        BodyText("${Strings.kindTitle(card.inspection.kind)} · ${card.propertyLabel.ifBlank { InspectionStrings.propertyRemoved }}")
        SupportingText(
            when {
                blocked -> InspectionStrings.deleteBlockedByExit
                card.inspection.status == STATUS_SEALED -> InspectionStrings.deleteConcluded
                else -> InspectionStrings.deleteDraft
            },
        )
        if (inDrive.value == true && !blocked) SupportingText(DriveSettingsStrings.staysThere)
        if (writingPdf && !blocked) SupportingText(InspectionStrings.deleteAfterPdf)
        DeletingStatus(action.busy)
        ErrorNotice(plan.error ?: action.error)
    }
}
