package vault.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.ui.AppContainer
import vault.ui.account.accountOffered
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.rememberActionRunner
import vault.ui.photos.PhotosStrings

// What is stored, what leaves the phone and how to erase it.
@Composable
fun PrivacyScreen(container: AppContainer) {
    var erasing by rememberSaveable { mutableStateOf(false) }
    val withDrive = container.drive != null
    val withAccount = accountOffered(container.account)
    ScrollScreen {
        ScreenHeading(PrivacyStrings.title(withAccount))
        BodyText(PrivacyStrings.localOnly(withDrive, withAccount))
        SectionTitle(PrivacyStrings.storedTitle)
        BodyText(PrivacyStrings.stored)
        DeferredLocation(container)
        SectionTitle(PrivacyStrings.sharedTitle)
        BodyText(PrivacyStrings.shared(withDrive, withAccount))
        if (withDrive) {
            SectionTitle(PrivacyStrings.driveTitle)
            BodyText(PrivacyStrings.driveBody)
        }
        if (withAccount) {
            SectionTitle(PrivacyStrings.accountTitle)
            BodyText(PrivacyStrings.accountBody)
        }
        SectionTitle(PrivacyStrings.eraseTitle)
        BodyText(PrivacyStrings.eraseBody)
        if (withDrive) BodyText(PrivacyStrings.eraseDrive)
        if (withAccount) BodyText(PrivacyStrings.eraseAccount)
        RowsCard {
            ActionRow(PrivacyStrings.eraseAll, { erasing = true }, icon = Icons.Outlined.DeleteForever, destructive = true)
        }
        container.privacyPolicyUrl?.let { PolicyLink(it) }
    }
    if (erasing) EraseAllDialog(container, onDismiss = { erasing = false })
}

@Composable
private fun DeferredLocation(container: AppContainer) {
    var available by remember(container) { mutableStateOf(false) }
    LaunchedEffect(container) {
        available = container.location.canRequestAfterDeferral() &&
            withContext(Dispatchers.Default) { container.locationPrompt.alreadyAsked() }
    }
    if (!available) return
    val action = rememberActionRunner()
    RowsCard {
        ActionRow(PhotosStrings.allowLocation, onClick = {
            action.run {
                container.location.request()
                available = container.location.canRequestAfterDeferral()
            }
        }, supporting = PhotosStrings.locationBody, enabled = !action.busy)
    }
}
