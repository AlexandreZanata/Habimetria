package vault.ui.concluded

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import vault.local.deviceUtcOffsetMinutes
import vault.local.db.LocalReport
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.verify.DetailLines
import vault.ui.verify.DisclosureRow
import vault.ui.verify.VerifyStrings

private enum class AdvancedDialog { ZIP, NEW_VERSION, DELETE }

// Closed by default: most people never need any of it.
@Composable
internal fun AdvancedOptions(
    container: AppContainer,
    data: ConcludedData,
    status: ReportStatus,
    reload: () -> Unit,
    onDeclare: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val stored = data.reports ?: return
    val report = (status as? ReportStatus.Ready)?.report
    val hasCpf = data.details?.identification?.cpf.isNullOrBlank().not()
    RowsCard {
        DisclosureRow(AdvancedStrings.title, open, { open = !open }, icon = Icons.Outlined.Tune, supporting = AdvancedStrings.help)
    }
    if (!open) return
    val id = data.card.inspection.id
    // While a PDF is being written its files are locked.
    val idle = status !is ReportStatus.Generating
    if (idle && stored.latest != null) {
        RowsCard {
            if (report != null) {
                FileRow(AdvancedStrings.zip, AdvancedStrings.zipHelp, Icons.Outlined.FolderZip) { dialog = AdvancedDialog.ZIP.name }
                RowDivider()
                FileRow(AdvancedStrings.again, AdvancedStrings.againHelp, Icons.Outlined.Refresh) { dialog = AdvancedDialog.NEW_VERSION.name }
                RowDivider()
            }
            FileRow(AdvancedStrings.verify, AdvancedStrings.verifyHelp, Icons.AutoMirrored.Outlined.FactCheck) {
                container.navigator.navigate(Route.VerifyReport(id))
            }
        }
    }
    if (report != null) DeclarationsSection(container, report, onDeclare)
    if (idle) OlderVersions(container, stored.versions.filter { it.id != (report ?: stored.latest)?.id }, hasCpf, reload)
    DetailsCard(stored, report ?: stored.latest, onDelete = if (idle) ({ dialog = AdvancedDialog.DELETE.name }) else null)
    val close = { dialog = null }
    when (dialog?.let(AdvancedDialog::valueOf)) {
        AdvancedDialog.ZIP -> report?.let {
            PackageShareDialog(container, it, hasCpf, onDismiss = close)
        }
        AdvancedDialog.NEW_VERSION -> NewVersionDialog(onDismiss = close) { container.finishing.generate(id, newVersion = true) }
        AdvancedDialog.DELETE -> (report ?: stored.latest)?.let { DeleteReportDialog(container, it, onDismiss = close, onDeleted = reload) }
        null -> Unit
    }
}

@Composable
private fun FileRow(title: String, help: String, icon: ImageVector, onClick: () -> Unit) =
    ActionRow(title, onClick, icon = icon, supporting = help)

@Composable
private fun DetailsCard(stored: StoredReports, report: LocalReport?, onDelete: (() -> Unit)?) {
    var open by rememberSaveable { mutableStateOf(false) }
    val offset = remember { deviceUtcOffsetMinutes() }
    RowsCard {
        DisclosureRow(VerifyStrings.technicalDetails, open, { open = !open })
        if (open) {
            DetailLines(reportDetailLines(stored, report, offset), Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
        }
        if (report != null && onDelete != null) {
            RowDivider()
            ActionRow(AdvancedStrings.deletePdf, onDelete, icon = Icons.Outlined.DeleteOutline, destructive = true)
        }
    }
}

@Composable
private fun NewVersionDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = ConfirmDialog(
    title = AdvancedStrings.againTitle,
    confirmLabel = AdvancedStrings.againConfirm,
    onDismiss = onDismiss,
    onConfirm = { onDismiss(); onConfirm() },
) { BodyText(AdvancedStrings.againBody) }
