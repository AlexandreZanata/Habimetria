package vault.ui.inspection

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.documents.PDF_MIME
import vault.documents.PlatformDocuments
import vault.local.LocalSession
import vault.local.STATUS_SEALED
import vault.local.reportFileName

// Opens or shares a finished PDF, checked against its receipt every time.
// Without `reportId` it uses the newest valid version. Returns what to
// tell the user when it could not be done, or null on success.
class ReportHandOff(private val session: LocalSession, private val documents: PlatformDocuments) {
    suspend fun share(inspectionId: String, reportId: String? = null): String? =
        withPdf(inspectionId, reportId) { path, name ->
            documents.share(path, PDF_MIME, name)
            null
        }

    suspend fun open(inspectionId: String, reportId: String? = null): String? =
        withPdf(inspectionId, reportId) { path, name ->
            if (documents.open(path, PDF_MIME, name)) null else InspectionStrings.noPdfApp
        }

    // Readable name for any file made from this Report.
    suspend fun fileName(inspectionId: String, version: Int, extension: String): String = withContext(Dispatchers.Default) {
        val card = session.cards.card(inspectionId)
        val inspection = card?.inspection
        reportFileName(
            kind = inspection?.kind.orEmpty(),
            propertyLabel = card?.propertyLabel.orEmpty(),
            sealedAtDevice = inspection?.takeIf { it.status == STATUS_SEALED }?.sealedAtDevice.orEmpty(),
            version = version,
            extension = extension,
        )
    }

    private suspend fun withPdf(inspectionId: String, reportId: String?, use: (path: String, name: String) -> String?): String? {
        val report = withContext(Dispatchers.Default) {
            if (reportId == null) session.reports.latestReady(inspectionId) else session.reports.reportById(reportId)
        } ?: return InspectionStrings.noReport
        val intact = withContext(Dispatchers.Default) {
            session.reports.verify(report.id).run { pdfIntact && receiptOk && declarationsIntact }
        }
        if (!intact) return InspectionStrings.alteredReport
        return use(session.reports.pdfPath(report.id), fileName(inspectionId, report.versionNumber, "pdf"))
    }
}
