package vault.ui.drive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.first
import vault.drive.DriveConnection
import vault.drive.DriveContents
import vault.drive.DriveCopy
import vault.drive.DriveExport
import vault.local.db.LocalReport
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PrimaryButton
import vault.ui.components.VaultSheet
import vault.ui.components.rememberActionRunner

// From the tap to the queue: explain, let Google ask, then ask what to
// save. `onFlow` stores each step; null closes the sheet.
@Composable
internal fun DriveSheet(
    container: AppContainer,
    drive: DriveExport,
    report: LocalReport,
    photos: Int,
    flow: DriveFlow,
    onFlow: (DriveFlow?) -> Unit,
    onSharePdf: () -> Unit,
) {
    val request by DriveRequests.state.collectAsState()
    val settings by drive.settings.collectAsState()
    var tapped by rememberSaveable { mutableStateOf<String?>(null) }
    val action = rememberActionRunner()
    val now = flow.follow(request, settings.connected)
    val answer = request?.takeIf { it.asker == flow.id }?.answer
    val offered = offeredContents(now.intent, photos)
    val close = {
        DriveRequests.drop(flow.id)
        onFlow(null)
    }
    val queue = { work: suspend () -> Unit ->
        action.run {
            container.changeDrive(work)
            close()
        }
    }
    LaunchedEffect(now) {
        if (now != flow) onFlow(now)
        // The same account resumes automatically. A changed account needs
        // an explicit tap on this Report before it can receive anything.
        if (now.step == DriveStep.CONNECTED && now.intent == DriveIntent.RECONNECT) {
            if (drive.copy(report.inspectionId, report.id).first() !is DriveCopy.Stopped) close()
        }
    }
    val resending = now.intent == DriveIntent.RECONNECT
    val choosing = now.step == DriveStep.CONNECTED
    VaultSheet(sheetTitle(now, offered), close, busy = action.busy) {
        if (!choosing) {
            DriveDisclosure(container)
            if (now.step == DriveStep.INTERRUPTED) Notice(DriveStrings.interrupted, NoticeKind.INFO)
            ConnectAnswer(answer)
            ConnectButton(
                answer = answer,
                waiting = now.step == DriveStep.WAITING_GOOGLE,
                withoutDrive = Strings.sharePdf,
                onConnect = { DriveRequests.start(container.scope, flow.id) { DriveLeaving.connectAfter(drive) } },
                onWithoutDrive = { close(); onSharePdf() },
            )
        } else {
            // Also tells a screen reader why the text around it changed.
            if (answer == DriveConnection.CONNECTED && !resending) Notice(DriveSettingsStrings.connectedNow, NoticeKind.SUCCESS)
            val selected = selectedContents(offered, DriveContents.entries.firstOrNull { it.name == tapped }, settings.lastContents)
            if (!resending) DriveChoice(offered, selected, settings.wifiOnly, !action.busy) { tapped = it.name }
            ErrorNotice(action.error)
            PrimaryButton(
                if (resending) Strings.tryAgain else DriveStrings.save, enabled = !action.busy,
                onClick = {
                    queue {
                        if (resending) drive.retry(report.inspectionId, report.id)
                        else drive.save(report.inspectionId, report.id, selected)
                    }
                },
            )
        }
    }
}

// A question only where there is something to choose.
internal fun sheetTitle(flow: DriveFlow, offered: List<DriveContents>): String = when {
    flow.step != DriveStep.CONNECTED || flow.intent == DriveIntent.RECONNECT -> DriveStrings.save
    flow.intent == DriveIntent.ADD_PHOTOS -> DriveStrings.addPhotos
    offered.size == 1 -> DriveStrings.save
    else -> DriveStrings.chooseTitle
}
