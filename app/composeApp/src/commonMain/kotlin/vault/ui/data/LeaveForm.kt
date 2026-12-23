package vault.ui.data

import androidx.compose.runtime.Composable
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.SupportingText

// Leaving with a value that could not be stored: names the fields, says
// why, and makes going back to them the easy answer.
@Composable
internal fun LeaveFormDialog(fields: List<String>, reasons: List<String>, onLeave: () -> Unit, onFix: () -> Unit) = ConfirmDialog(
    title = ReportDataStrings.leaveTitle(fields),
    confirmLabel = ReportDataStrings.leaveAnyway,
    dismissLabel = ReportDataStrings.fix,
    onConfirm = onLeave,
    onDismiss = onFix,
) {
    reasons.distinct().forEach { BodyText(it) }
    SupportingText(ReportDataStrings.leaveBody)
}
