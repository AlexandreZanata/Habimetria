package vault.ui.drive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.drive.DriveContents
import vault.drive.DriveCopy
import vault.drive.DriveExport
import vault.local.db.LocalReport
import vault.local.deviceUtcOffsetMinutes
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.brand.brand
import vault.ui.components.ButtonPair
import vault.ui.components.ErrorNotice
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.VaultProgress
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLinkOpener
import vault.ui.components.rememberLoader

// Where the copy of this Report stands. Keyed by the Report: a new version
// starts from nothing and never shows the state of the one before it.
@Composable
internal fun DrivePanel(container: AppContainer, drive: DriveExport, report: LocalReport, photos: Int, onSharePdf: () -> Unit) =
    key(report.id) {
        val stored by remember(drive) { drive.copy(report.inspectionId, report.id) }.collectAsState(null)
        var flow by rememberSaveable(stateSaver = DriveFlowSaver) { mutableStateOf(null) }
        stored?.let { ReportCopy(container, drive, report, it, photos, onFlow = { next -> flow = next }) }
        flow?.let { DriveSheet(container, drive, report, photos, it, onFlow = { next -> flow = next }, onSharePdf) }
    }

@Composable
private fun ReportCopy(
    container: AppContainer,
    drive: DriveExport,
    report: LocalReport,
    copy: DriveCopy,
    photos: Int,
    onFlow: (DriveFlow) -> Unit,
) {
    val inspectionId = report.inspectionId
    val other = rememberLoader(refresh = copy == DriveCopy.None) { drive.holdsCopyOf(inspectionId) }
    val offset = remember { deviceUtcOffsetMinutes() }
    val action = rememberActionRunner()
    val links = rememberLinkOpener()
    val settings by drive.settings.collectAsState()
    val state = drivePanelState(copy, otherFiles = other.value == true, photos, offset, settings.account)
    fun begin(intent: DriveIntent) = onFlow(startDriveFlow(intent, drive.settings.value.connected))
    fun change(work: suspend () -> Unit) = action.run { container.changeDrive(work) }
    fun act(next: DriveAction) = when (next) {
        DriveAction.SAVE -> begin(DriveIntent.SAVE)
        DriveAction.RECONNECT -> begin(DriveIntent.RECONNECT)
        DriveAction.CANCEL -> change { drive.cancel(inspectionId, report.id) }
        DriveAction.RETRY, DriveAction.CONFIRM -> change { drive.retry(inspectionId, report.id) }
        DriveAction.SAVE_PDF_ONLY -> change { drive.save(inspectionId, report.id, DriveContents.PDF) }
        DriveAction.VERIFY -> container.navigator.navigate(Route.VerifyReport(inspectionId))
        DriveAction.OPEN -> (copy as? DriveCopy.Saved)?.link?.let { links.open(it, DriveStrings.noApp(it)) } ?: Unit
    }
    PanelCard {
        StatusLine(state)
        if (state.mood == DriveMood.SENDING) VaultProgress(state.progress)
        state.count?.let { SupportingText(it) }
        state.detail?.let { SupportingText(it) }
        ErrorNotice(links.problem)
        ErrorNotice(action.error)
        if (state.offersCancel && state.action != null) {
            ButtonPair(secondary = { PanelButton(DriveAction.CANCEL, action.busy, ::act) }, primary = { PanelButton(state.action, action.busy, ::act) })
        } else {
            state.action?.let { PanelButton(it, action.busy, ::act) }
        }
        if (state.offersPhotos) SecondaryButton(DriveStrings.addPhotos, { begin(DriveIntent.ADD_PHOTOS) }, enabled = !action.busy)
    }
}

@Composable
private fun PanelButton(action: DriveAction, busy: Boolean, onAct: (DriveAction) -> Unit) =
    SecondaryButton(driveActionLabel(action), { onAct(action) }, enabled = !busy)

// One node that stays while its text changes, so each change is announced.
@Composable
private fun StatusLine(state: DrivePanelState) {
    val brand = MaterialTheme.brand
    val (icon, ink) = when (state.mood) {
        DriveMood.OFFER, DriveMood.SENDING -> Icons.Outlined.CloudUpload to MaterialTheme.colorScheme.primary
        DriveMood.WAITING -> Icons.Outlined.Schedule to MaterialTheme.colorScheme.primary
        DriveMood.SAVED -> Icons.Filled.CheckCircle to brand.success
        DriveMood.STOPPED -> Icons.Outlined.WarningAmber to brand.warning
    }
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        Text(state.status, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
    }
}
