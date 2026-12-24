package vault.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import vault.local.CompareSummary
import vault.local.KIND_TECHNICAL
import vault.local.ReportDetails
import vault.local.ReportField
import vault.local.RoomProgress
import vault.local.db.LocalRoom
import vault.ui.components.ActionRow
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScreenSpacing
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.data.ReportLabels
import vault.ui.data.reportIssueText
import vault.ui.photos.PhotosStrings

@Composable
internal fun ReviewGaps(gaps: List<RoomProgress>, enabled: Boolean, onOpen: (LocalRoom) -> Unit) {
    if (gaps.isEmpty()) return Notice(ReviewStrings.noGaps, NoticeKind.SUCCESS)
    Column(verticalArrangement = ScreenSpacing) {
        SectionTitle(ReviewStrings.gaps)
        SupportingText(ReviewStrings.gapsHint)
        RowsCard {
            gaps.forEachIndexed { index, gap ->
                if (index > 0) RowDivider()
                ActionRow(
                    PhotosStrings.photographRoom(gap.room.label), { onOpen(gap.room) },
                    icon = Icons.Outlined.PhotoCamera, supporting = ReviewStrings.missing(gap), enabled = enabled,
                )
            }
        }
    }
}

@Composable
internal fun ReviewChanges(changes: CompareSummary, enabled: Boolean, onCompare: () -> Unit) {
    Column(verticalArrangement = ScreenSpacing) {
        SectionTitle(ReviewStrings.changes)
        RowsCard {
            ActionRow(
                ReviewStrings.compare, onCompare, icon = Icons.AutoMirrored.Outlined.CompareArrows,
                supporting = ReviewStrings.changes(changes), enabled = enabled,
            )
        }
        SupportingText(ReviewStrings.changesHint)
    }
}

// One row for the form and one for each field that stops finishing, which
// opens the form at that field.
@Composable
internal fun ReviewReportData(report: ReportCheck, kind: String, enabled: Boolean, onOpen: (field: String?) -> Unit) {
    val technical = kind == KIND_TECHNICAL
    val listed = report.issues.filter { it.field != ReportField.PROFILE }
    Column(verticalArrangement = ScreenSpacing) {
        SectionTitle(ReviewStrings.reportData)
        RowsCard {
            ActionRow(
                ReviewStrings.openReportData, { onOpen(null) }, icon = Icons.Outlined.Description, enabled = enabled,
                supporting = when {
                    report.details == null -> ReviewStrings.reportBroken
                    listed.isNotEmpty() -> ReviewStrings.fieldsToCheck(listed.size)
                    technical -> ReviewStrings.reportComplete
                    else -> ReviewStrings.reportOptional
                },
            )
            listed.forEach { issue ->
                RowDivider()
                ActionRow(
                    ReportLabels.name(issue.field, technical, report.details ?: ReportDetails()),
                    { onOpen(issue.field.name) }, supporting = reportIssueText(issue), enabled = enabled,
                )
            }
        }
    }
}
