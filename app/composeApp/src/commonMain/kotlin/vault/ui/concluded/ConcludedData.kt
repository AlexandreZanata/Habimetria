package vault.ui.concluded

import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.InspectionCard
import vault.local.KIND_EXIT
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.REPORT_READY
import vault.local.ReportDetails
import vault.local.ReportDetailsRepository
import vault.local.STATUS_SEALED
import vault.local.db.LocalReport
import vault.local.externalSignedPath

internal class ConcludedData(
    val card: InspectionCard,
    // This exit has an entry to be compared with.
    val hasEntry: Boolean,
    // What the user filled in, as frozen; null when it cannot be read.
    val details: ReportDetails?,
    // Null when the key store cannot be opened now.
    val reports: StoredReports?,
) {
    val concluded: Boolean get() = card.inspection.status == STATUS_SEALED
}

// Newest READY version first. Interrupted attempts are not versions.
internal class StoredReports(
    val versions: List<LocalReport>,
    val dataSha256: String?,
    val dataFormat: Int?,
    val signerKeyId: String?,
    val keyInHardware: Boolean,
    val hasSignedCopy: Boolean,
) {
    val latest: LocalReport? get() = versions.firstOrNull()
}

internal suspend fun concludedData(session: LocalSession, inspectionId: String): ConcludedData {
    val card = session.cards.card(inspectionId) ?: throw LocalValidationException("inspection not found")
    return ConcludedData(
        card = card,
        hasEntry = card.inspection.kind == KIND_EXIT && session.compare.hasLinkedEntry(inspectionId),
        details = orNull { ReportDetailsRepository(session.db).frozen(inspectionId) },
        reports = orNull { storedReports(session, inspectionId) },
    )
}

private suspend fun storedReports(session: LocalSession, inspectionId: String): StoredReports {
    val manifest = session.reports.manifestFor(inspectionId)
    val versions = manifest?.let { session.reports.versions(it.id) }.orEmpty().filter { it.status == REPORT_READY }
    val latest = versions.firstOrNull()
    return StoredReports(
        versions = versions,
        dataSha256 = manifest?.canonicalSha256,
        dataFormat = manifest?.formatVersion,
        signerKeyId = manifest?.signerKeyId,
        keyInHardware = manifest?.hardwareBacked == true,
        hasSignedCopy = latest != null && SIGNING_METHODS.any {
            FileSystem.SYSTEM.exists(externalSignedPath(session.filesDir, latest.id, it).toPath())
        },
    )
}

// One unreadable part must not take the whole page down.
private suspend fun <T : Any> orNull(read: suspend () -> T): T? = try {
    read()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
