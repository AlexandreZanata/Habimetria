package vault.ui.start

import androidx.compose.runtime.Composable
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.data.ReportDataStrings
import vault.ui.data.openReports

// Stores one change and has every open screen read the DRAFT again.
internal typealias SetupChange = suspend (suspend () -> Unit) -> Unit

@Composable
internal fun KindChangeDialog(
    container: AppContainer,
    inspectionId: String,
    target: String,
    change: SetupChange,
    onDismiss: () -> Unit,
) {
    val action = rememberActionRunner()
    ConfirmDialog(
        title = SetupStrings.changeKindTitle(target),
        confirmLabel = SetupStrings.changeKindAction(target),
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                // The change starts from the stored report. Text still
                // waiting to be written would be lost with the old form.
                if (openReports.settle(inspectionId)) {
                    change { container.session.kindChange.changeKind(inspectionId, target) }
                    container.leaveReportData(inspectionId)
                    onDismiss()
                } else {
                    action.error = ReportDataStrings.notStored
                }
            }
        },
    ) {
        BodyText(SetupStrings.kindKeeps)
        SupportingText(SetupStrings.kindClears)
        SupportingText(SetupStrings.kindConsequence(target))
        ErrorNotice(action.error)
    }
}

// The form open below was built for the other kind of report.
private fun AppContainer.leaveReportData(inspectionId: String) {
    if (navigator.current is Route.ReportData) navigator.navigate(Route.Review(inspectionId))
}
