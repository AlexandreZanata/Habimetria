package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.ReportFailure
import vault.local.db.LocalReport
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.CheckRow
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.shell.LocalMessenger

// Explains one way of signing at a time and keeps the copy the user
// brings back. The app signs nothing and approves nothing here.
@Composable
internal fun ExternalSigningPage(container: AppContainer, report: LocalReport) {
    var method by rememberSaveable { mutableStateOf(SIGNING_METHODS.first()) }
    var acknowledged by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var altered by rememberSaveable { mutableStateOf(false) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    val revision by SignedCopyRevision.value.collectAsState()
    val copies = rememberLoader(report.id, refresh = revision) { signedCopies(container.session, report) }
    val sharing = rememberReportSharing(container, report.inspectionId, onAltered = { altered = true })
    val kept = copies.value.orEmpty()
    val replacing = kept.any { it.method == method }
    ScrollScreen(
        footer = {
            ErrorNotice(problem ?: action.error)
            if (action.busy) BusyStatus(SigningStrings.saving)
            PrimaryButton(if (replacing) SigningStrings.replace else SigningStrings.register, enabled = acknowledged && !action.busy, onClick = {
                action.run {
                    problem = null
                    when (val outcome = container.addSignedCopy(report, method)) {
                        SignedCopyOutcome.NotChosen -> Unit
                        is SignedCopyOutcome.Refused -> problem = outcome.reason
                        SignedCopyOutcome.Kept -> {
                            acknowledged = false
                            messenger.show(SigningStrings.saved)
                        }
                    }
                }
            })
        },
    ) {
        ScreenHeading(SigningStrings.heading, SigningStrings.body)
        SectionTitle(SigningStrings.methodQuestion)
        ChipGroup {
            SIGNING_METHODS.forEach { choice ->
                ChoiceChip(SigningStrings.method(choice), choice == method, enabled = !action.busy, onClick = {
                    method = choice
                    acknowledged = false
                })
            }
        }
        PanelCard {
            SigningStrings.stepsOf(method).forEachIndexed { index, step -> BodyText("${index + 1}. $step") }
        }
        ErrorNotice(if (altered) failureAdvice(ReportFailure.REPORT_ALTERED).text else sharing.problem)
        SecondaryButton(
            if (sharing.sharing) ConcludedStrings.checkingPdf else SigningStrings.shareToSign, { sharing.share(report.id) },
            icon = Icons.Outlined.Share, enabled = !sharing.busy && !altered,
        )
        ErrorNotice(copies.error, onRetry = copies::reload)
        SignedCopies(container, report, kept)
        if (replacing) SupportingText(SigningStrings.replaces)
        CheckRow(SigningStrings.acknowledge, acknowledged, { acknowledged = it }, enabled = !action.busy)
    }
}
