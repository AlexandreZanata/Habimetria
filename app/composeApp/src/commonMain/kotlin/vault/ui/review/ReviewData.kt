package vault.ui.review

import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.CompareSummary
import vault.local.CompareTag
import vault.local.FindingRow
import vault.local.JourneySnapshot
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.PositionPair
import vault.local.ReportDetails
import vault.local.ReportDetailsRepository
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind
import vault.local.RoomProgress
import vault.local.db.LocalEvidence
import vault.local.issues
import vault.ui.data.documentDamaged
import vault.ui.data.settleReport

// Everything Review shows, read together so its parts never disagree.
internal class ReviewData(
    val snapshot: JourneySnapshot,
    val address: String,
    val report: ReportCheck,
    val photos: List<LocalEvidence>,
    val problems: List<FindingRow>,
    // Null when this is not an exit with a linked entry.
    val changes: CompareSummary?,
    // Photos whose original file is gone or incomplete.
    val lostFiles: Set<String>,
) {
    val kind: String get() = snapshot.inspection.kind
    val gaps: List<RoomProgress> = snapshot.rooms.filter { it.missing.isNotEmpty() }
    private val rooms = snapshot.rooms.associateBy { it.room.id }

    fun roomOf(photo: LocalEvidence): String? = rooms[photo.roomId]?.room?.label
    fun hasRoom(photo: LocalEvidence): Boolean = photo.roomId in rooms
}

// `stored` is false while something typed in the form is not on disk yet.
internal class ReportCheck(val details: ReportDetails?, val issues: List<ReportIssue>, val stored: Boolean)

internal suspend fun LocalSession.reviewData(inspectionId: String): ReviewData {
    // First of all: the last thing typed is part of what is checked here.
    val kind = repository.getInspection(inspectionId)?.kind ?: throw LocalValidationException("inspection not found")
    val stored = settleReport(inspectionId, kind)
    val snapshot = journey.snapshot(inspectionId) ?: throw LocalValidationException("inspection not found")
    val photos = repository.evidencesFor(inspectionId)
    return ReviewData(
        snapshot = snapshot,
        address = repository.addressFor(inspectionId) ?: snapshot.propertyLabel,
        report = reportCheck(inspectionId, snapshot.inspection.kind, stored),
        photos = photos,
        problems = findings.findingRows(inspectionId),
        changes = if (compare.hasLinkedEntry(inspectionId)) changesSoFar(compare.pairsForExit(inspectionId)) else null,
        lostFiles = photos.filterNot { hasOriginal(it) }.map { it.id }.toSet(),
    )
}

private suspend fun LocalSession.reportCheck(inspectionId: String, kind: String, stored: Boolean): ReportCheck {
    val details = try {
        ReportDetailsRepository(db).get(inspectionId)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        return ReportCheck(null, listOf(ReportIssue(ReportField.PROFILE, ReportIssueKind.INVALID)), stored)
    }
    val found = details.issues(kind)
    val lost = ReportIssue(ReportField.RESPONSIBILITY_DOCUMENT, ReportIssueKind.INVALID)
    val issues = if (documentDamaged(details)) (found + lost).distinctBy { it.field }.sortedBy { it.field } else found
    return ReportCheck(details, issues, stored)
}

// Only a position photographed on both visits can be compared, so the rest
// never counts as work still open.
internal fun changesSoFar(pairs: List<PositionPair>): CompareSummary {
    val ready = pairs.filter { it.entryEvidence != null && it.exitEvidence != null }
    return CompareSummary(
        pairs = ready.size,
        tagged = ready.count { it.tag != null },
        changed = pairs.count { it.tag == CompareTag.CHANGED },
        wear = pairs.count { it.tag == CompareTag.WEAR },
    )
}

// Size only: sealing opens and decodes every file, and says which failed.
private fun LocalSession.hasOriginal(photo: LocalEvidence): Boolean =
    runCatching { FileSystem.SYSTEM.metadata(originals.originalPath(photo.id).toPath()).size == photo.size }.getOrDefault(false)
