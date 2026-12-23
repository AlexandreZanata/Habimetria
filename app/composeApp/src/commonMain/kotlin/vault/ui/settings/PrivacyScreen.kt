package vault.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.LocalStoreException
import vault.ui.AppContainer
import vault.ui.HostedService
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.CheckRow
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.drive.DriveSettingsStrings
import vault.ui.shell.LocalMessenger

// What is stored, what leaves the phone and how to erase it.
@Composable
fun PrivacyScreen(container: AppContainer) {
    var erasing by rememberSaveable { mutableStateOf(false) }
    val withDrive = container.drive != null
    ScrollScreen {
        ScreenHeading(PrivacyStrings.title)
        if (HostedService.ORIGIN == null) BodyText(PrivacyStrings.localOnly(withDrive))
        SectionTitle(PrivacyStrings.storedTitle)
        BodyText(PrivacyStrings.stored)
        SectionTitle(PrivacyStrings.sharedTitle)
        BodyText(PrivacyStrings.shared(withDrive))
        if (withDrive) {
            SectionTitle(PrivacyStrings.driveTitle)
            BodyText(PrivacyStrings.driveBody)
        }
        SectionTitle(PrivacyStrings.eraseTitle)
        BodyText(PrivacyStrings.eraseBody)
        if (withDrive) BodyText(PrivacyStrings.eraseDrive)
        RowsCard {
            ActionRow(PrivacyStrings.eraseAll, { erasing = true }, icon = Icons.Outlined.DeleteForever, destructive = true)
        }
        container.privacyPolicyUrl?.let { PolicyLink(it) }
    }
    if (erasing) EraseAllDialog(container, onDismiss = { erasing = false })
}

// The tick is a second, separate decision: one stray tap erases nothing.
@Composable
private fun EraseAllDialog(container: AppContainer, onDismiss: () -> Unit) {
    var understood by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    val inDrive = container.drive?.settings?.collectAsState()?.value?.connected == true
    ConfirmDialog(
        title = PrivacyStrings.confirmTitle,
        confirmLabel = PrivacyStrings.confirm,
        destructive = true,
        busy = action.busy,
        confirmEnabled = understood,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                try {
                    container.eraseAllData(onErased = { googleTold ->
                        messenger.show(if (googleTold) PrivacyStrings.erased else PrivacyStrings.erasedGoogleNotTold)
                    })
                } catch (_: LocalStoreException) {
                    action.error = PrivacyStrings.incomplete
                }
            }
        },
    ) {
        BodyText(PrivacyStrings.confirmBody)
        SupportingText(PrivacyStrings.confirmCopies)
        if (inDrive) SupportingText("${DriveSettingsStrings.eraseDisconnects} ${DriveSettingsStrings.staysThere}")
        CheckRow(PrivacyStrings.understood, understood, { understood = it }, enabled = !action.busy)
        if (action.busy) BusyStatus(PrivacyStrings.erasing)
        ErrorNotice(action.error)
    }
}
