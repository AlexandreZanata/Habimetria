package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceTime
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.ConcludedBadge
import vault.ui.components.ErrorNotice
import vault.ui.components.FeaturedPanel
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText
import vault.ui.drive.DrivePanel
import vault.ui.inspection.DeleteInspectionDialog
import vault.ui.inspection.InspectionStrings

// In the order a person needs it: it is finished, share it, keep a copy,
// what comes next, and only then everything else.
@Composable
internal fun ResultPage(
    container: AppContainer,
    data: ConcludedData,
    status: ReportStatus,
    loadError: String?,
    reload: () -> Unit,
    onAltered: (String) -> Unit,
    onPage: (ConcludedPage) -> Unit,
) {
    val card = data.card
    val id = card.inspection.id
    var deleting by rememberSaveable { mutableStateOf(false) }
    val sharing = rememberReportSharing(container, id, onAltered)
    val generate = { newVersion: Boolean -> container.finishing.generate(id, newVersion) }
    ScrollScreen(footer = reportFooter(status, sharing, generate)) {
        ResultHeading(data)
        ErrorNotice(loadError, onRetry = reload)
        FeaturedPanel(ConcludedStrings.title, statusSentence(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        ReportPanel(status, sharing, generate, onCancel = { container.finishing.cancel(id) }, onRetryReading = reload)
        if (status is ReportStatus.Ready) {
            val drive = container.drive
            if (drive == null) {
                Notice(ConcludedStrings.keepCopy, NoticeKind.INFO)
            } else {
                DrivePanel(container, drive, status.report, card.photoCount, onSharePdf = { sharing.share(status.report.id) })
            }
            SupportingText(ConcludedStrings.sharingIsNotAgreement)
        }
        NextSteps(container, data)
        RowsCard {
            ActionRow(
                ConcludedStrings.photosAndProblems, { container.navigator.navigate(Route.ConcludedPhotos(id)) },
                icon = Icons.Outlined.PhotoLibrary, supporting = ConcludedStrings.photosHelp(card.photoCount, card.findingCount),
            )
        }
        TechnicalExtras(container, data, status, onSign = { onPage(ConcludedPage.SIGNING) })
        AdvancedOptions(container, data, status, reload, onDeclare = { onPage(ConcludedPage.DECLARATION) })
        RowsCard {
            val writing = status is ReportStatus.Generating
            ActionRow(
                InspectionStrings.deleteAction, { deleting = true },
                icon = Icons.Outlined.DeleteOutline, destructive = true, enabled = !writing,
                supporting = if (writing) InspectionStrings.deleteAfterPdf else null,
            )
        }
    }
    if (deleting) DeleteInspectionDialog(container, card, onDismiss = { deleting = false })
}

@Composable
private fun ResultHeading(data: ConcludedData) {
    val card = data.card
    val offset = remember { deviceUtcOffsetMinutes() }
    ScreenHeading(Strings.kindTitle(card.inspection.kind), card.propertyLabel.ifBlank { InspectionStrings.propertyRemoved })
    ConcludedBadge()
    formatDeviceTime(card.inspection.sealedAtDevice, offset)?.let { SupportingText(ConcludedStrings.concludedOn(it)) }
}

private fun statusSentence(status: ReportStatus): String = when (status) {
    ReportStatus.Unavailable -> ConcludedStrings.bodyUnavailable
    ReportStatus.NotGenerated -> ConcludedStrings.bodyMissing
    is ReportStatus.Generating -> ConcludedStrings.bodyGenerating
    is ReportStatus.Ready -> ConcludedStrings.bodyReady
    is ReportStatus.Failed -> ConcludedStrings.bodyFailed
}
