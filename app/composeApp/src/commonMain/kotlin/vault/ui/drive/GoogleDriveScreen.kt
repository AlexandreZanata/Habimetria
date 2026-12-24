package vault.ui.drive

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.drive.DriveConnection
import vault.drive.DriveExport
import vault.drive.DriveSettings
import vault.local.newLocalId
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PrimaryButton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SwitchRow
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLinkOpener
import vault.ui.settings.PolicyLink
import vault.ui.shell.LocalMessenger

// `Ajustes` > `Google Drive`. The row that opens it exists only where the
// feature does. Connecting and disconnecting swap the content below and
// outlive this screen, so how they ended is read from the process.
@Composable
fun GoogleDriveScreen(container: AppContainer) {
    val drive = container.drive ?: return
    val settings by drive.settings.collectAsState()
    val asker = rememberSaveable { newLocalId("drive") }
    var asking by rememberSaveable { mutableStateOf(false) }
    val leaving by DriveLeaving.state.collectAsState()
    val last by DriveRequests.state.collectAsState()
    val request = last?.takeIf { it.asker == asker }
    val messenger = LocalMessenger.current
    LaunchedEffect(request) {
        if (request?.answer == DriveConnection.CONNECTED) {
            messenger.show(DriveSettingsStrings.connectedNow)
            DriveRequests.drop(asker)
        }
    }
    LaunchedEffect(leaving) {
        if (leaving == DriveLeave.TOLD) {
            messenger.show(DriveSettingsStrings.disconnected)
            DriveLeaving.forget()
        }
    }
    val connect = { DriveRequests.start(container.scope, asker) { DriveLeaving.connectAfter(drive) } }
    if (settings.connected) {
        ConnectedDrive(
            container, drive, settings, request, leaving == DriveLeave.TELLING_GOOGLE,
            onConnect = connect, onDisconnect = { asking = true },
        )
    } else {
        DisconnectedDrive(container, request, leaving, connect)
    }
    if (asking) DisconnectDialog(onDismiss = { asking = false }) { DriveLeaving.start(container.scope, drive) }
}

// The button that asks is pinned below and its answer comes at the top, so
// the page goes back there to show it.
@Composable
private fun DisconnectedDrive(container: AppContainer, request: DriveRequest?, leaving: DriveLeave?, onConnect: () -> Unit) {
    val scroll = rememberScrollState()
    val answer = request?.answer
    LaunchedEffect(answer, leaving) {
        if (answer != null || leaving == DriveLeave.NOT_TOLD) scroll.animateScrollTo(0)
    }
    ScrollScreen(
        scroll = scroll,
        footer = {
            if (leaving == DriveLeave.TELLING_GOOGLE) {
                BusyStatus(DriveSettingsStrings.disconnecting)
            } else {
                ConnectButton(
                    answer = answer,
                    waiting = request != null && answer == null,
                    withoutDrive = DriveStrings.goToInspections,
                    onConnect = onConnect,
                    onWithoutDrive = { container.navigator.selectDestination(Route.Home) },
                )
            }
        },
    ) {
        ScreenHeading(DriveStrings.save, DriveSettingsStrings.notConnected)
        if (leaving == DriveLeave.NOT_TOLD) Notice(DriveSettingsStrings.googleNotTold, NoticeKind.WARNING)
        ConnectAnswer(answer)
        DriveDisclosure(container)
    }
}

@Composable
private fun ConnectedDrive(
    container: AppContainer,
    drive: DriveExport,
    settings: DriveSettings,
    request: DriveRequest?,
    leaving: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val action = rememberActionRunner()
    val links = rememberLinkOpener()
    val folder = settings.folderLink
    val waiting = request != null && request.answer == null
    ScrollScreen(footer = if (!settings.lostPermission) null else {
        {
            if (waiting) BusyStatus(DriveStrings.waitingGoogle)
            PrimaryButton(DriveStrings.reconnect, onConnect, enabled = !waiting && !leaving)
        }
    }) {
        ScreenHeading(
            if (settings.lostPermission) DriveStrings.name else DriveSettingsStrings.connectedTitle,
            settings.account?.let(DriveSettingsStrings::account) ?: DriveSettingsStrings.accountUnknown,
        )
        if (settings.lostPermission) {
            Notice(DriveSettingsStrings.lostPermissionBody, NoticeKind.WARNING, title = DriveSettingsStrings.lostPermissionTitle)
            ConnectAnswer(request?.answer)
        } else {
            BodyText(DriveSettingsStrings.howToSave)
        }
        ErrorNotice(links.problem)
        ErrorNotice(action.error)
        RowsCard {
            ActionRow(
                DriveSettingsStrings.openFolder, { folder?.let { links.open(it, DriveStrings.noApp(it)) } },
                icon = Icons.Outlined.Folder, enabled = folder != null,
                supporting = if (folder == null) DriveSettingsStrings.noFolder else DriveSettingsStrings.openFolderHelp,
            )
            RowDivider()
            SwitchRow(
                DriveSettingsStrings.wifiOnly, settings.wifiOnly,
                { value -> action.run { container.changeDrive { drive.setWifiOnly(value) } } },
                Modifier.padding(horizontal = 16.dp),
                supporting = DriveSettingsStrings.wifiOnlyHelp, enabled = !action.busy,
            )
        }
        RowsCard {
            ActionRow(
                DriveSettingsStrings.disconnect, onDisconnect,
                icon = Icons.AutoMirrored.Outlined.Logout, destructive = true, enabled = !action.busy && !leaving,
            )
        }
        container.privacyPolicyUrl?.let { PolicyLink(it) }
    }
}
