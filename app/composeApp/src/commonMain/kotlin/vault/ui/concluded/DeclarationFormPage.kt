package vault.ui.concluded

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.DeclarationIntent
import vault.local.ReportDeclarations
import vault.local.db.LocalReport
import vault.local.newLocalId
import vault.local.personalCertificateSigner
import vault.ui.AppContainer
import vault.ui.components.BusyStatus
import vault.ui.components.CheckRow
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner
import vault.ui.shell.BackInterceptor
import vault.ui.shell.LocalMessenger

private const val MAX_NAME = 200
private const val MAX_ROLE = 100
private const val MAX_NOTE = 10_000
private val Sentences = KeyboardOptions(KeyboardCapitalization.Sentences)
private val Words = KeyboardOptions(KeyboardCapitalization.Words)

private enum class Work { NONE, CHOOSING, CHECKING }

// Always an explicit act: an intent, a confirmation, and one button. The
// text typed here survives leaving the page; the certificate never does.
@Composable
internal fun DeclarationFormPage(container: AppContainer, report: LocalReport, onRegistered: () -> Unit) {
    var intentName by rememberSaveable { mutableStateOf(DeclarationIntent.RECEIVED.name) }
    var name by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var withCertificate by rememberSaveable { mutableStateOf(false) }
    var acknowledged by rememberSaveable { mutableStateOf(false) }
    val form = rememberSaveable { newLocalId("form") }
    val saves by DeclarationSaves.states.collectAsState()
    val save = saves[form]
    var problem by remember { mutableStateOf<String?>(null) }
    var work by remember { mutableStateOf(Work.NONE) }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    val certificate = rememberCertificateDraft(remember { personalCertificateSigner() }, container.files)
    val intent = DeclarationIntent.valueOf(intentName)
    val identity = certificate?.identity.takeIf { withCertificate }
    val complete = acknowledged && (intent != DeclarationIntent.DISAGREED || note.isNotBlank()) && (!withCertificate || identity != null)
    val busy = action.busy || save == DeclarationSave.Running

    fun start(kind: Work, block: suspend () -> Unit) = action.run {
        problem = null
        DeclarationSaves.clearFailure(form)
        work = kind
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            problem = declarationFailureText(e)
        } finally {
            work = Work.NONE
        }
    }

    // The entry is being signed: wait for the answer.
    BackInterceptor(container.navigator, enabled = save == DeclarationSave.Running) { true }
    LaunchedEffect(save) {
        if (save == DeclarationSave.Done) {
            certificate?.clear()
            onRegistered()
            messenger.show(DeclarationStrings.saved)
        }
    }
    ScrollScreen(
        footer = {
            ErrorNotice((save as? DeclarationSave.Failed)?.reason ?: problem)
            if (save == DeclarationSave.Running) BusyStatus(DeclarationStrings.saving)
            PrimaryButton(DeclarationStrings.register, enabled = complete && !busy, onClick = {
                problem = null
                val path = certificate?.file?.path.takeIf { withCertificate }
                val secret = if (path == null) charArrayOf() else certificate?.password.orEmpty().toCharArray()
                // Read now: the screen may be gone when the work starts.
                val typed = Triple(name, role, note)
                DeclarationSaves.start(container.scope, form) {
                    withContext(Dispatchers.Default) {
                        val session = container.session
                        ReportDeclarations(session.db, session.filesDir, session.signer)
                            .append(report.id, intent, typed.first, typed.second, typed.third, acknowledged = true, path, secret)
                    }
                }
            })
        },
    ) {
        ScreenHeading(DeclarationStrings.heading, DeclarationStrings.body)
        ChipGroup {
            DeclarationIntent.entries.forEach { choice ->
                ChoiceChip(DeclarationStrings.choice(choice), choice == intent, enabled = !busy, onClick = {
                    intentName = choice.name
                    acknowledged = false
                })
            }
        }
        VaultTextField(name, { name = it.take(MAX_NAME) }, DeclarationStrings.name, keyboardOptions = Words, enabled = !busy)
        VaultTextField(
            role, { role = it.take(MAX_ROLE) }, DeclarationStrings.role,
            helper = DeclarationStrings.roleExample, keyboardOptions = Sentences, enabled = !busy,
        )
        val disagrees = intent == DeclarationIntent.DISAGREED
        VaultTextField(
            note, { note = it.take(MAX_NOTE) }, if (disagrees) DeclarationStrings.disagreement else DeclarationStrings.note,
            helper = if (disagrees && note.isBlank()) DeclarationStrings.disagreementNeeded else null,
            singleLine = false, minLines = 3, keyboardOptions = Sentences, enabled = !busy,
        )
        if (certificate != null) {
            SwitchRow(
                DeclarationStrings.certificateSwitch, withCertificate,
                {
                    withCertificate = it
                    acknowledged = false
                    certificate.clear()
                },
                supporting = DeclarationStrings.certificateHelp, enabled = !busy,
            )
            if (withCertificate) {
                CertificateFields(
                    certificate, busy, checking = work == Work.CHECKING,
                    onChoose = { start(Work.CHOOSING) { certificate.choose() } },
                    onCheck = { start(Work.CHECKING) { certificate.check() } },
                )
            }
        }
        if (!withCertificate) SupportingText(DeclarationStrings.withoutCertificate)
        CheckRow(DeclarationStrings.acknowledge(intent), acknowledged, { acknowledged = it }, enabled = !busy)
    }
}
