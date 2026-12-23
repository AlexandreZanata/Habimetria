package vault.ui.concluded

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceTime
import vault.ui.Strings
import vault.ui.components.BusyStatus
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.QuietButton
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.inspection.InspectionStrings

// Below the panel: progress, the second action, or why there is no PDF.
@Composable
internal fun ReportPanel(
    status: ReportStatus,
    sharing: ReportSharing,
    generate: (newVersion: Boolean) -> Unit,
    onCancel: () -> Unit,
    onRetryReading: () -> Unit,
) {
    when (status) {
        ReportStatus.NotGenerated -> Unit
        ReportStatus.Unavailable -> ErrorNotice(Strings.actionFailed, onRetry = onRetryReading)
        is ReportStatus.Generating -> PanelCard {
            BusyStatus(InspectionStrings.generating, progress = status.progress)
            // Outside the live region: a screen reader would read every page.
            if (status.pages > 0) SupportingText(ConcludedStrings.page(status.page, status.pages))
            // It stops between two pages, so the tap is answered here.
            var cancelling by remember { mutableStateOf(false) }
            QuietButton(
                if (cancelling) ConcludedStrings.cancellingPdf else ConcludedStrings.cancelPdf,
                { cancelling = true; onCancel() }, enabled = !cancelling,
            )
        }
        is ReportStatus.Failed ->
            Notice(failureAdvice(status.reason).text, NoticeKind.WARNING, title = ConcludedStrings.pdfProblem)
        is ReportStatus.Ready -> ReadyReport(status, sharing, generate)
    }
}

@Composable
private fun ReadyReport(status: ReportStatus.Ready, sharing: ReportSharing, generate: (Boolean) -> Unit) {
    val report = status.report
    val offset = remember { deviceUtcOffsetMinutes() }
    SecondaryButton(Strings.openPdf, { sharing.open(report.id) }, icon = Icons.Outlined.PictureAsPdf, enabled = !sharing.busy)
    if (report.versionNumber > 1) {
        SupportingText(ConcludedStrings.version(report.versionNumber, formatDeviceTime(report.completedAtDevice, offset)))
    }
    status.newerFailed?.let { reason ->
        val advice = failureAdvice(reason)
        Notice(
            "${ConcludedStrings.previousStillValid} ${advice.text}", NoticeKind.WARNING,
            title = ConcludedStrings.newVersionFailed,
            actionLabel = if (advice.next == NextTry.NONE) null else Strings.tryAgain,
            onAction = { generate(true) },
        )
    }
}

// Null while there is nothing useful to press.
internal fun reportFooter(
    status: ReportStatus,
    sharing: ReportSharing,
    generate: (newVersion: Boolean) -> Unit,
): (@Composable ColumnScope.() -> Unit)? = when (footerAction(status)) {
    FooterAction.NONE -> null
    FooterAction.SHARE -> {
        {
            ErrorNotice(sharing.problem)
            PrimaryButton(
                if (sharing.sharing) ConcludedStrings.checkingPdf else Strings.sharePdf,
                { (status as? ReportStatus.Ready)?.let { sharing.share(it.report.id) } },
                icon = Icons.Outlined.Share, enabled = !sharing.busy,
            )
        }
    }
    // After a failure the unfinished version is resumed, never a new one.
    FooterAction.GENERATE -> { { PrimaryButton(Strings.generatePdf, { generate(status is ReportStatus.Failed) }) } }
    FooterAction.GENERATE_AGAIN -> { { PrimaryButton(ConcludedStrings.generateAgain, { generate(true) }) } }
}
