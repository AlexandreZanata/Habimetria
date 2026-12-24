package vault.ui.data

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.ReportField
import vault.ui.Strings
import vault.ui.components.BusyStatus
import vault.ui.components.ErrorNotice
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.shell.LocalMessenger

private const val KIB = 1024L
private const val MIB = KIB * KIB

private val ReportView.documentLabel: String
    get() = ReportDataStrings.document(ReportLabels.documentType(draft.value))

// The attached ART/RRT: name, size and the way to choose another.
@Composable
internal fun ReportDocumentField(view: ReportView) {
    val attachment = view.form.attachment
    val document = view.draft.value.responsibilityDocument
    Column(
        Modifier.focusTarget(view.focus, ReportField.RESPONSIBILITY_DOCUMENT.name, byTap = true),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(view.documentLabel, style = MaterialTheme.typography.titleSmall)
        SupportingText(document?.let { "${it.name} · ${fileSizeText(it.size)}" } ?: ReportDataStrings.documentHelp)
        if (attachment.busy) {
            BusyStatus(ReportDataStrings.attaching)
        } else {
            ErrorNotice(attachment.problem ?: view.missing(ReportField.RESPONSIBILITY_DOCUMENT))
        }
        SecondaryButton(
            if (document == null) ReportDataStrings.chooseDocument else ReportDataStrings.replaceDocument,
            attachment::choose,
            icon = Icons.Outlined.AttachFile,
            enabled = !attachment.busy,
        )
    }
}

// A document left from a technical Inspection that became a rental one.
// The file itself stays a while, so undoing brings it back whole.
@Composable
internal fun LeftoverDocument(view: ReportView) {
    val document = view.draft.value.responsibilityDocument ?: return
    val messenger = LocalMessenger.current
    SupportingText("${view.documentLabel}: ${document.name}")
    SecondaryButton(ReportDataStrings.removeDocument, {
        view.draft.change { it.copy(responsibilityDocument = null) }
        messenger.show(ReportDataStrings.documentRemoved, Strings.undo) { view.draft.attach(document) }
    })
}

// 340 KB, 1,2 MB.
internal fun fileSizeText(bytes: Long): String {
    if (bytes < MIB) return "${maxOf(1, (bytes + KIB / 2) / KIB)} KB"
    val tenths = (bytes * 10 + MIB / 2) / MIB
    return "${tenths / 10},${tenths % 10} MB"
}
