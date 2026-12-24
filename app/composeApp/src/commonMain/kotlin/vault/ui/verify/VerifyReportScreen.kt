package vault.ui.verify

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.BusyStatus
import vault.ui.components.ErrorNotice
import vault.ui.components.LoadedContent
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader

// Checks files, not people: a ZIP somebody sent, or the Report of one
// Inspection of this phone.
@Composable
fun VerifyReportScreen(container: AppContainer, inspectionId: String?) {
    if (inspectionId == null) ReceivedReport(container) else LocalReportPage(container, inspectionId)
}

@Composable
private fun ReceivedReport(container: AppContainer) {
    val received = container.receivedCheck
    val state by received.state.collectAsState()
    val issuers = rememberLoader { container.session.trust.list() }
    // The route stays in the stack when the phone is only rotated.
    DisposableEffect(received) {
        onDispose { if (Route.VerifyReport() !in container.navigator.stack.value) received.clear() }
    }
    val current = state
    val busy = current is ReceivedState.Working
    ScrollScreen(
        footer = {
            PrimaryButton(
                if (current is ReceivedState.Done) VerifyStrings.chooseAnother else VerifyStrings.choose,
                received::choose,
                icon = Icons.Outlined.FolderZip,
                enabled = !busy,
            )
        },
    ) {
        ScreenHeading(VerifyStrings.receivedTitle, VerifyStrings.receivedBody)
        when (current) {
            ReceivedState.Idle -> Unit
            is ReceivedState.Working -> BusyStatus(VerifyStrings.checking)
            is ReceivedState.Failed -> ErrorNotice(current.message)
            is ReceivedState.Done -> {
                SupportingText(VerifyStrings.file(current.fileName))
                CheckResult(current.check, local = false, container.session.trust, issuers.value.orEmpty(), issuers::reload)
            }
        }
        if (current !is ReceivedState.Done) SupportingText(VerifyStrings.receivedHelp)
        ErrorNotice(issuers.error, onRetry = issuers::reload)
        CheckLimits()
        KnownIssuers(container.session.trust, issuers.value.orEmpty(), issuers::reload)
    }
}

@Composable
private fun LocalReportPage(container: AppContainer, inspectionId: String) {
    val result = rememberLoader(inspectionId) { checkLocalReport(container.session, inspectionId) }
    val issuers = rememberLoader { container.session.trust.list() }
    ScrollScreen {
        ScreenHeading(VerifyStrings.localTitle, VerifyStrings.localBody)
        LoadedContent(result, skeleton = { BusyStatus(VerifyStrings.checking) }) { value ->
            val check = value.check
            if (check == null) {
                Notice(VerifyStrings.notGenerated, NoticeKind.INFO)
            } else {
                CheckResult(check, local = true, container.session.trust, issuers.value.orEmpty(), issuers::reload)
            }
        }
        CheckLimits()
    }
}
