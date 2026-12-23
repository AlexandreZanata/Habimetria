package vault.ui.concluded

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.documents.ZIP_MIME
import vault.local.db.LocalReport
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.ReportHandOff

// Says what the ZIP is for and what personal data leaves with it before
// anything is written. The export publishes its file only when complete.
@Composable
internal fun PackageShareDialog(container: AppContainer, report: LocalReport, hasCpf: Boolean, onDismiss: () -> Unit) {
    val action = rememberActionRunner()
    var problem by remember { mutableStateOf<String?>(null) }
    ConfirmDialog(
        title = AdvancedStrings.zipTitle,
        confirmLabel = AdvancedStrings.zipConfirm,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                problem = null
                try {
                    val path = withContext(Dispatchers.Default) { container.session.reports.exportZip(report.id) }
                    val name = ReportHandOff(container.session, container.documents)
                        .fileName(report.inspectionId, report.versionNumber, "zip")
                    container.documents.share(path, ZIP_MIME, name)
                    onDismiss()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    problem = fileFailureText(e, AdvancedStrings.zipAltered)
                }
            }
        },
    ) {
        BodyText(AdvancedStrings.zipPurpose)
        Notice(
            if (hasCpf) "${AdvancedStrings.zipContents} ${AdvancedStrings.zipFullCpf}" else AdvancedStrings.zipContents,
            NoticeKind.WARNING,
        )
        if (action.busy) BusyStatus(AdvancedStrings.zipBusy)
        ErrorNotice(problem)
    }
}
