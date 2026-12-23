package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.db.LocalReport
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceTime
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.ButtonPair
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.VaultSheet
import vault.ui.components.rememberLoader

@Composable
internal fun OlderVersions(container: AppContainer, versions: List<LocalReport>, hasCpf: Boolean, reload: () -> Unit) {
    if (versions.isEmpty()) return
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    SectionTitle(AdvancedStrings.olderVersions)
    RowsCard {
        versions.forEachIndexed { index, report ->
            if (index > 0) RowDivider()
            ActionRow(versionTitle(report), { openId = report.id }, icon = Icons.Outlined.PictureAsPdf)
        }
    }
    versions.firstOrNull { it.id == openId }?.let {
        VersionSheet(container, it, hasCpf, onDismiss = { openId = null }, onDeleted = reload)
    }
}

// Declarations and signed copies belong to the version they were made on,
// so this is the only place where those of an older one can be reached.
@Composable
private fun VersionSheet(
    container: AppContainer,
    report: LocalReport,
    hasCpf: Boolean,
    onDismiss: () -> Unit,
    onDeleted: () -> Unit,
) {
    var altered by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var zipping by rememberSaveable { mutableStateOf(false) }
    val copies = rememberLoader(report.id) { signedCopies(container.session, report) }
    val sharing = rememberReportSharing(container, report.inspectionId, onAltered = { altered = true })
    VaultSheet(versionTitle(report), onDismiss) {
        if (altered) {
            ErrorNotice(AdvancedStrings.versionAltered)
        } else {
            ErrorNotice(sharing.problem)
            ButtonPair(
                secondary = { SecondaryButton(Strings.openPdf, { sharing.open(report.id) }, enabled = !sharing.busy) },
                primary = {
                    SecondaryButton(
                        if (sharing.sharing) ConcludedStrings.checkingPdf else Strings.sharePdf,
                        { sharing.share(report.id) }, enabled = !sharing.busy,
                    )
                },
            )
            SecondaryButton(AdvancedStrings.zipOfVersion, { zipping = true }, icon = Icons.Outlined.FolderZip, enabled = !sharing.busy)
        }
        ErrorNotice(copies.error, onRetry = copies::reload)
        SignedCopies(container, report, copies.value.orEmpty())
        DeclarationsSection(container, report, onDeclare = null)
        SecondaryButton(
            AdvancedStrings.deleteThisPdf, { deleting = true },
            icon = Icons.Outlined.DeleteOutline, destructive = true, enabled = !sharing.busy,
        )
    }
    if (zipping) PackageShareDialog(container, report, hasCpf, onDismiss = { zipping = false })
    if (deleting) DeleteReportDialog(container, report, onDismiss = { deleting = false }, onDeleted = { onDismiss(); onDeleted() })
}

@Composable
private fun versionTitle(report: LocalReport): String {
    val offset = remember { deviceUtcOffsetMinutes() }
    return ConcludedStrings.version(report.versionNumber, formatDeviceTime(report.completedAtDevice, offset))
}
