package vault.ui.verify

import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.DeclarationCheck
import vault.local.LocalSession
import vault.local.ReportDeclarations
import vault.local.db.LocalReport

// Null check: the Inspection has no finished PDF yet.
internal class LocalCheckResult(val check: ReportCheck?)

// Reads and hashes every file of the newest finished Report in place, so
// nothing is copied and nothing is left to clean.
internal suspend fun checkLocalReport(session: LocalSession, inspectionId: String): LocalCheckResult {
    val report = session.reports.latestReady(inspectionId) ?: return LocalCheckResult(null)
    val verification = session.reports.verify(report.id)
    val pdfExists = FileSystem.SYSTEM.exists(session.reports.pdfPath(report.id).toPath())
    val photos = session.repository.evidencesFor(inspectionId).size
    val declarations = if (verification.declarationsIntact) session.declarationsOf(report) else emptyList()
    return LocalCheckResult(localCheck(verification, pdfExists, photos, report.signerKeyId, declarations))
}

// Reports of the first versions of the app have no declarations to read.
private fun LocalSession.declarationsOf(report: LocalReport): List<DeclarationCheck> = try {
    ReportDeclarations(db, filesDir, signer).check(report)
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    emptyList()
}
