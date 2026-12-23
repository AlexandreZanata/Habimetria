package vault.ui.drive

import androidx.compose.runtime.Composable
import vault.drive.DriveConnection
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PrimaryButton
import vault.ui.components.SupportingText
import vault.ui.settings.PolicyLink

// Read before Google's own screen: what is saved, where, and who sees it.
// The same text opens from a Report and from `Ajustes`.
@Composable
internal fun DriveDisclosure(container: AppContainer) {
    BodyText(DriveStrings.whatIsSaved)
    BodyText(DriveStrings.onlyItsFiles)
    BodyText(DriveStrings.nothingToUs)
    SupportingText(DriveStrings.googleAsks)
    container.privacyPolicyUrl?.let { PolicyLink(it) }
}

// Never in a pinned footer: with large text it needs room to scroll.
@Composable
internal fun ConnectAnswer(answer: DriveConnection?) {
    val advice = connectAdvice(answer)
    advice.text?.let { Notice(it, if (advice.action == ConnectAction.CONNECT) NoticeKind.INFO else NoticeKind.WARNING) }
}

// The single button of that text. It changes with what Google answered.
@Composable
internal fun ConnectButton(
    answer: DriveConnection?,
    waiting: Boolean,
    withoutDrive: String,
    onConnect: () -> Unit,
    onWithoutDrive: () -> Unit,
) {
    if (waiting) BusyStatus(DriveStrings.waitingGoogle)
    when (connectAdvice(answer).action) {
        ConnectAction.CONNECT -> PrimaryButton(DriveStrings.connect, onConnect, enabled = !waiting)
        ConnectAction.TRY_AGAIN -> PrimaryButton(Strings.tryAgain, onConnect, enabled = !waiting)
        ConnectAction.WITHOUT_DRIVE -> PrimaryButton(withoutDrive, onWithoutDrive)
    }
}
