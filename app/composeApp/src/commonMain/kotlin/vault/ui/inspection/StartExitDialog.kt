package vault.ui.inspection

import androidx.compose.runtime.Composable
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner

// Explains the exit before creating it: same Rooms, entry photo beside
// each new one, and a comparison that never assigns liability.
@Composable
fun StartExitDialog(container: AppContainer, tenancyId: String, entryDate: String?, onDismiss: () -> Unit) {
    val action = rememberActionRunner()
    ConfirmDialog(
        title = InspectionStrings.exitTitle,
        confirmLabel = InspectionStrings.exitStart,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                container.openExit(tenancyId)
                onDismiss()
            }
        },
    ) {
        BodyText(InspectionStrings.exitBody(entryDate))
        SupportingText(InspectionStrings.exitDecision)
        ErrorNotice(action.error)
    }
}
