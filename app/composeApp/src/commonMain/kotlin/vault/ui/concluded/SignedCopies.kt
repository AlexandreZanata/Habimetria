package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.documents.PDF_MIME
import vault.local.LocalSession
import vault.local.db.LocalReport
import vault.local.externalSignedPath
import vault.local.isPadesReadyPdf
import vault.local.verifyExternalCopy
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.ReportHandOff

internal class SignedCopy(val method: String, val state: SignedCopyState)

// ORIGINAL_CHANGED: the copy is a whole PDF, but the one it was made from
// is no longer the one generated here. The copy may be the only good file
// left, so it is never called damaged and can still leave the phone.
internal enum class SignedCopyState { KEPT, ORIGINAL_CHANGED, DAMAGED }

internal fun signedCopies(session: LocalSession, report: LocalReport): List<SignedCopy> = SIGNING_METHODS
    .map { it to externalSignedPath(session.filesDir, report.id, it).toPath() }
    .filter { (_, path) -> FileSystem.SYSTEM.exists(path) }
    .map { (method, path) ->
        val matches = verifyExternalCopy(session.filesDir, report, method) != null
        SignedCopy(method, signedCopyState(matches) { FileSystem.SYSTEM.read(path) { readByteArray() } })
    }

internal fun signedCopyState(matchesOriginal: Boolean, bytes: () -> ByteArray): SignedCopyState = when {
    matchesOriginal -> SignedCopyState.KEPT
    isPadesReadyPdf(bytes()) -> SignedCopyState.ORIGINAL_CHANGED
    else -> SignedCopyState.DAMAGED
}

// Kept, never approved: only the issuing authority can say that a
// signature is valid.
@Composable
internal fun SignedCopies(container: AppContainer, report: LocalReport, copies: List<SignedCopy>) {
    if (copies.isEmpty()) return
    SectionTitle(SigningStrings.copies)
    copies.forEach { copy ->
        PanelCard {
            Text(SigningStrings.method(copy.method), style = MaterialTheme.typography.titleSmall)
            if (copy.state == SignedCopyState.DAMAGED) {
                SupportingText(SigningStrings.copyDamaged)
            } else {
                if (copy.state == SignedCopyState.ORIGINAL_CHANGED) SupportingText(SigningStrings.originalChanged)
                SupportingText(SigningStrings.notVerified)
                ShareCopyButton(container, report, copy.method)
            }
        }
    }
}

@Composable
private fun ShareCopyButton(container: AppContainer, report: LocalReport, method: String) {
    val action = rememberActionRunner()
    val handOff = remember(container) { ReportHandOff(container.session, container.documents) }
    ErrorNotice(action.error)
    SecondaryButton(SigningStrings.shareCopy, icon = Icons.Outlined.Share, enabled = !action.busy, onClick = {
        action.run {
            val name = signedFileName(method, handOff.fileName(report.inspectionId, report.versionNumber, "pdf"))
            container.documents.share(externalSignedPath(container.session.filesDir, report.id, method), PDF_MIME, name)
        }
    })
}
