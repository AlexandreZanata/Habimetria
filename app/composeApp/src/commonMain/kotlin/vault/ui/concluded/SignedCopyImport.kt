package vault.ui.concluded

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.documents.PDF_MIME
import vault.local.LocalSession
import vault.local.db.LocalReport
import vault.local.registerExternalSignedCopy
import vault.ui.AppContainer
import vault.ui.verify.discardCopy

private const val MAX_SIGNED_BYTES = 50L * 1024 * 1024

// Counts the signed copies kept in this process, so a screen recreated
// while the file picker was in front also learns about the new one.
internal object SignedCopyRevision {
    val value = MutableStateFlow(0)
}

internal sealed interface SignedCopyOutcome {
    data object Kept : SignedCopyOutcome
    data object NotChosen : SignedCopyOutcome
    data class Refused(val reason: String) : SignedCopyOutcome
}

// Picks the copy signed elsewhere and keeps it beside the Report. Runs in
// the application scope: rotating the phone while the picker is open
// recreates the screen, and the chosen file must still be kept.
internal suspend fun AppContainer.addSignedCopy(report: LocalReport, method: String): SignedCopyOutcome = scope.async {
    try {
        val picked = files.pick(PDF_MIME, MAX_SIGNED_BYTES) ?: return@async SignedCopyOutcome.NotChosen
        withContext(Dispatchers.Default) { session.keepSignedCopy(report, method, picked.path) }
        SignedCopyRevision.value.update { it + 1 }
        SignedCopyOutcome.Kept
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SignedCopyOutcome.Refused(SigningStrings.failure(e))
    }
}.await()

// Nothing suspends here, so the temporary copy is always deleted.
private fun LocalSession.keepSignedCopy(report: LocalReport, method: String, picked: String) {
    try {
        val bytes = FileSystem.SYSTEM.read(picked.toPath()) { readByteArray() }
        registerExternalSignedCopy(filesDir, report, method, bytes, acknowledged = true)
    } finally {
        discardCopy(picked)
    }
}
