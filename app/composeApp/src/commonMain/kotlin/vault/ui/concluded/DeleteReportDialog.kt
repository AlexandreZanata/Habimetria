package vault.ui.concluded

import androidx.compose.runtime.Composable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.db.LocalReport
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.DeletingStatus
import vault.ui.shell.LocalMessenger

@Composable
internal fun DeleteReportDialog(container: AppContainer, report: LocalReport, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = AdvancedStrings.deleteTitle,
        confirmLabel = AdvancedStrings.deleteConfirm,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                // Together: the last result still names the PDF that is gone,
                // and rotating the phone must not leave it behind.
                withContext(Dispatchers.Default) {
                    container.session.reports.deleteReport(report.id)
                    container.finishing.forget(report.inspectionId)
                }
                onDeleted()
                onDismiss()
                messenger.show(AdvancedStrings.deleted)
            }
        },
    ) {
        BodyText(ConcludedStrings.version(report.versionNumber, null))
        SupportingText(AdvancedStrings.deleteGoes)
        SupportingText(AdvancedStrings.deleteStays)
        DeletingStatus(action.busy)
        ErrorNotice(action.error)
    }
}
