package vault.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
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
import vault.ui.shell.LocalMessenger

// What is stored, what leaves the phone and how to erase it.
@Composable
fun PrivacyScreen(container: AppContainer) {
    var erasing by rememberSaveable { mutableStateOf(false) }
    ScrollScreen {
        ScreenHeading(PrivacyStrings.title)
        if (HostedService.ORIGIN == null) BodyText(PrivacyStrings.localOnly)
        SectionTitle(PrivacyStrings.storedTitle)
        BodyText(PrivacyStrings.stored)
        SectionTitle(PrivacyStrings.sharedTitle)
        BodyText(PrivacyStrings.shared)
        SectionTitle(PrivacyStrings.eraseTitle)
        BodyText(PrivacyStrings.eraseBody)
        RowsCard {
            ActionRow(PrivacyStrings.eraseAll, { erasing = true }, icon = Icons.Outlined.DeleteForever, destructive = true)
        }
        container.privacyPolicyUrl?.let { PolicyLink(it) }
    }
    if (erasing) EraseAllDialog(container, onDismiss = { erasing = false })
}

// The app itself has no internet permission: the page opens in the browser.
@Composable
private fun PolicyLink(url: String) {
    val browser = LocalUriHandler.current
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    RowsCard {
        ActionRow(
            PrivacyStrings.policy,
            onClick = {
                problem = null
                try {
                    browser.openUri(url)
                } catch (_: IllegalArgumentException) {
                    problem = PrivacyStrings.noBrowser(url)
                }
            },
            icon = Icons.Outlined.Policy,
            supporting = PrivacyStrings.policyBody,
        )
    }
    ErrorNotice(problem)
}

// The tick is a second, separate decision: one stray tap erases nothing.
@Composable
private fun EraseAllDialog(container: AppContainer, onDismiss: () -> Unit) {
    var understood by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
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
                    container.eraseAllData(onErased = { messenger.show(PrivacyStrings.erased) })
                } catch (_: LocalStoreException) {
                    action.error = PrivacyStrings.incomplete
                }
            }
        },
    ) {
        BodyText(PrivacyStrings.confirmBody)
        SupportingText(PrivacyStrings.confirmCopies)
        CheckRow(PrivacyStrings.understood, understood, { understood = it }, enabled = !action.busy)
        if (action.busy) BusyStatus(PrivacyStrings.erasing)
        ErrorNotice(action.error)
    }
}
