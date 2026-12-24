package vault.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.ReportDetails
import vault.local.formatIsoDate
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.SupportingText

// The last question: what will be printed and what can no longer change.
@Composable
internal fun FinishDialog(data: ReviewData, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val details = data.report.details ?: ReportDetails()
    ConfirmDialog(
        title = ReviewStrings.confirmTitle,
        confirmLabel = ReviewStrings.confirmAction,
        dismissLabel = if (data.gaps.isEmpty()) ReviewStrings.goBack else ReviewStrings.goBackToComplete,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        Fact(ReviewStrings.address, printedAddress(data.address, details))
        if (details.authorName.isNotBlank()) Fact(ReviewStrings.responsible, details.authorName.trim())
        Fact(ReviewStrings.date, formatIsoDate(details.context.inspectionDate) ?: ReviewStrings.dateNow)
        Fact(ReviewStrings.content, ReviewStrings.counts(data.photos.size, data.problems.size))
        if (data.gaps.isNotEmpty()) Notice(ReviewStrings.openGaps(data.gaps), NoticeKind.WARNING)
        BodyText(ReviewStrings.seal)
        SupportingText(ReviewStrings.clock)
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SupportingText(label)
        BodyText(value)
    }
}

// Street from the Property and city from the report data, as printed.
internal fun printedAddress(address: String, details: ReportDetails): String {
    val city = listOf(details.propertyMunicipality, details.propertyState).map { it.trim() }.filter { it.isNotEmpty() }
    return listOf(address.trim(), city.joinToString(" / ")).filter { it.isNotEmpty() }.joinToString("\n")
}
