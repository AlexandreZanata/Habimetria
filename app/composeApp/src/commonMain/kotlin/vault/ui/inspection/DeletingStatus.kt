package vault.ui.inspection

import androidx.compose.runtime.Composable
import vault.ui.components.BusyStatus
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoadingVisible

// Why a confirmed deletion has not ended. Stored files are locked while
// any PDF is being written, so it can wait for the one of another
// Inspection. An ordinary deletion ends before this appears.
@Composable
internal fun DeletingStatus(deleting: Boolean) {
    if (!rememberLoadingVisible(deleting)) return
    BusyStatus(InspectionStrings.deleting)
    SupportingText(InspectionStrings.deletingWaits)
}
