package vault.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okio.FileSystem
import vault.local.db.LocalEvidence
import vault.local.db.VaultDatabase
import vault.rooms.RoomCoverage

class SealBlockedException(val reasons: List<String>, val eligibility: SealEligibility? = null) :
    IllegalStateException("seal blocked: ${reasons.joinToString(", ")}")

// Eligibility reason codes (UI maps them to pt-BR copy). UNREADABLE and
// WITHOUT_ROOM carry a count after ":"; the ids are in SealEligibility.
const val SEAL_EMPTY = "empty"
const val SEAL_UNREADABLE = "unreadable"
const val SEAL_WITHOUT_ROOM = "without-room"
const val SEAL_TOO_MANY_PHOTOS = "too-many-photos"
const val SEAL_PACKAGE_SIZE = "package-size"
const val SEAL_ALREADY = "already-sealed"
const val SEAL_NOT_DRAFT = "not-draft"
const val SEAL_REPORT_DETAILS = "report-details"
// Asked for a PDF before the Inspection was sealed.
const val SEAL_REQUIRED = "not-sealed"

data class CoverageGap(
    val roomId: String,
    val label: String,
    val percent: Int,
    val missing: List<ShotCategory>,
)

data class SealEligibility(
    val inspectionId: String,
    val rooms: Int,
    val evidences: Int,
    val findings: Int,
    val gaps: List<CoverageGap>,
    val unreadable: List<String>,
    val alreadySealed: Boolean,
    val canSeal: Boolean,
    val reasons: List<String>,
    val withoutRoom: List<String> = emptyList(),
    val reportIssues: List<ReportIssue> = emptyList(),
)

// Names everything that stops sealing. Without `openFiles` it reads rows
// only, so Review can ask on every visit; seal() always opens and decodes
// every original.
internal class SealAssessor(
    private val db: VaultDatabase,
    private val originals: OriginalStore,
    private val fs: FileSystem,
) {
    private val sources = ReportSources(originals, fs)

    suspend fun assess(inspectionId: String, openFiles: Boolean): SealEligibility {
        val inspection = db.inspectionDao().get(inspectionId)
            ?: throw LocalValidationException("inspection not found")
        val alreadySealed = db.manifestDao().getByInspection(inspectionId) != null
        val rooms = db.roomDao().listForInspection(inspectionId)
        val evidences = db.evidenceDao().listForInspection(inspectionId)
        val byRoom = evidences.groupBy { it.roomId }
        val gaps = rooms.map { room ->
            val shots = shotCoverage(room.naCategories, byRoom[room.id].orEmpty().groupingBy { it.shotCategory }.eachCount())
            val percent = RoomCoverage(room.roomKey, shots.required.map { it.name }, shots.covered.keys.map { it.name }.toSet()).percent()
            CoverageGap(room.id, room.label, percent, shots.missing)
        }
        val unreadable = evidences.filterNot { evidence ->
            currentCoroutineContext().ensureActive()
            photoSizeAllowed(evidence.size) && (!openFiles || opens(evidence))
        }.map { it.id }
        val roomIds = rooms.mapTo(mutableSetOf()) { it.id }
        val withoutRoom = evidences.filter { it.roomId !in roomIds }.map { it.id }
        val report = assessReport(inspectionId, inspection.kind, openFiles)
        val reasons = buildList {
            if (alreadySealed) add(SEAL_ALREADY) else if (inspection.status != STATUS_DRAFT) add(SEAL_NOT_DRAFT)
            if (evidences.isEmpty()) add(SEAL_EMPTY)
            if (!report.valid) add(SEAL_REPORT_DETAILS)
            if (unreadable.isNotEmpty()) add("$SEAL_UNREADABLE:${unreadable.size}")
            if (withoutRoom.isNotEmpty()) add("$SEAL_WITHOUT_ROOM:${withoutRoom.size}")
            if (evidences.size > MAX_SEAL_PHOTOS) add(SEAL_TOO_MANY_PHOTOS)
            if (!fitsPackage(evidences.map { it.size }, report.documentBytes)) add(SEAL_PACKAGE_SIZE)
        }
        return SealEligibility(
            inspectionId = inspectionId,
            rooms = rooms.size,
            evidences = evidences.size,
            findings = rooms.sumOf { db.findingDao().listForRoom(it.id).size },
            gaps = gaps,
            unreadable = unreadable,
            alreadySealed = alreadySealed,
            canSeal = reasons.isEmpty(),
            reasons = reasons,
            withoutRoom = withoutRoom,
            reportIssues = report.issues,
        )
    }

    private fun opens(evidence: LocalEvidence): Boolean =
        try { sources.readable(evidence); true } catch (_: Exception) { false }

    private fun opens(document: ResponsibilityDocument): Boolean =
        try { ResponsibilityDocuments(originals.filesDir, fs).verified(document); true } catch (_: Exception) { false }

    private data class ReportCheck(val valid: Boolean, val issues: List<ReportIssue>, val documentBytes: Long)

    // validate() decides; the issues only name what it refuses.
    private suspend fun assessReport(inspectionId: String, kind: String, openFiles: Boolean): ReportCheck {
        val details = try {
            ReportDetailsRepository(db).get(inspectionId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return ReportCheck(false, listOf(ReportIssue(ReportField.PROFILE, ReportIssueKind.INVALID)), 0)
        }
        val document = details.responsibilityDocument
        val damaged = openFiles && document?.wellFormed() == true && !opens(document)
        val issues = details.issues(kind) +
            if (damaged) listOf(ReportIssue(ReportField.RESPONSIBILITY_DOCUMENT, ReportIssueKind.INVALID)) else emptyList()
        val accepted = runCatching { details.validate(kind) }.isSuccess
        return ReportCheck(accepted && !damaged, issues.sortedBy { it.field }, document?.size ?: 0)
    }
}
