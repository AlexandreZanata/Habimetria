package vault.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import vault.local.KIND_EXIT
import vault.local.STATUS_SEALED

// Inspection deletion: DRAFT and SEALED both removable with explicit
// confirmation. Rows delete in FK order inside one transaction; files
// clean up after the commit and never gate it: OrphanSweep retries.
// Comparison tags belong to the exit and go with it. An entry that an
// exit still points to is kept, so the exit never loses its other half.
enum class InspectionBlockReason {
    HAS_COMPARISONS,
    HAS_EXIT,
}

sealed interface InspectionDeleteOutcome {
    data object Deleted : InspectionDeleteOutcome
    data object Missing : InspectionDeleteOutcome
    data class Blocked(val reason: InspectionBlockReason) : InspectionDeleteOutcome
}

sealed interface InspectionRemovalPlan {
    data object Missing : InspectionRemovalPlan
    data class Blocked(val reason: InspectionBlockReason) : InspectionRemovalPlan
    data class Ready(
        val sealed: Boolean,
        val evidenceIds: List<String>,
        val reportIds: List<String>,
    ) : InspectionRemovalPlan
}

@Dao
interface InspectionRemovalDao {
    @Query("SELECT * FROM inspections WHERE id = :id")
    suspend fun getInspection(id: String): LocalInspection?

    @Query("SELECT id FROM rooms WHERE inspectionId = :inspectionId")
    suspend fun roomIds(inspectionId: String): List<String>

    @Query("SELECT id FROM evidences WHERE inspectionId = :inspectionId")
    suspend fun evidenceIds(inspectionId: String): List<String>

    @Query("SELECT * FROM manifests WHERE inspectionId = :inspectionId")
    suspend fun manifest(inspectionId: String): LocalManifest?

    @Query("SELECT * FROM reports WHERE manifestId = :manifestId")
    suspend fun reports(manifestId: String): List<LocalReport>

    @Query("SELECT COUNT(*) FROM comparisons WHERE entryRoomId IN (:roomIds) OR exitRoomId IN (:roomIds)")
    suspend fun comparisonCount(roomIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM visual_diffs WHERE entryRoomId IN (:roomIds) OR exitRoomId IN (:roomIds)")
    suspend fun visualDiffCount(roomIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM inspections WHERE tenancyId = :tenancyId AND kind = 'exit'")
    suspend fun exitCount(tenancyId: String): Int

    // The attachment is one file shared by id: a later Inspection or a
    // frozen Manifest may still bind the same document.
    @Query(
        "SELECT (SELECT COUNT(*) FROM inspection_report_details WHERE instr(json, :documentId) > 0) + " +
            "(SELECT COUNT(*) FROM manifests WHERE instr(canonicalJson, :documentId) > 0)",
    )
    suspend fun documentUses(documentId: String): Int

    // Earlier versions kept the tags of a Room deleted from the draft exit.
    // Nothing else could remove them, and they would block the entry forever.
    @Query(
        "DELETE FROM comparisons WHERE exitRoomId IN (SELECT id FROM rooms WHERE inspectionId = :exitInspectionId) " +
            "OR (tenancyId = (SELECT tenancyId FROM inspections WHERE id = :exitInspectionId) " +
            "AND exitRoomId NOT IN (SELECT id FROM rooms))",
    )
    suspend fun deleteExitComparisons(exitInspectionId: String)

    @Query(
        "DELETE FROM visual_diffs WHERE exitInspectionId = :exitInspectionId " +
            "OR exitRoomId IN (SELECT id FROM rooms WHERE inspectionId = :exitInspectionId)",
    )
    suspend fun deleteExitDiffs(exitInspectionId: String)

    @Query("DELETE FROM findings WHERE roomId IN (SELECT id FROM rooms WHERE inspectionId = :inspectionId)")
    suspend fun deleteFindings(inspectionId: String)

    @Query("DELETE FROM evidences WHERE inspectionId = :inspectionId")
    suspend fun deleteEvidences(inspectionId: String)

    @Query("DELETE FROM ai_suggestions WHERE inspectionId = :inspectionId")
    suspend fun deleteSuggestions(inspectionId: String)

    @Query("DELETE FROM rooms WHERE inspectionId = :inspectionId")
    suspend fun deleteRooms(inspectionId: String)

    @Query("DELETE FROM reports WHERE manifestId = :manifestId")
    suspend fun deleteReports(manifestId: String)

    @Query("DELETE FROM manifests WHERE inspectionId = :inspectionId")
    suspend fun deleteManifest(inspectionId: String)

    @Query("DELETE FROM inspection_report_details WHERE inspectionId = :inspectionId")
    suspend fun deleteDetails(inspectionId: String)

    @Query("DELETE FROM inspections WHERE id = :inspectionId")
    suspend fun deleteInspection(inspectionId: String): Int

    // inspections is the only FK to tenancies; comparisons, visual diffs
    // and the optional server mirror reference it by id without one.
    @Query(
        "DELETE FROM tenancies WHERE id = :tenancyId " +
            "AND NOT EXISTS (SELECT 1 FROM inspections WHERE tenancyId = :tenancyId) " +
            "AND NOT EXISTS (SELECT 1 FROM comparisons WHERE tenancyId = :tenancyId) " +
            "AND NOT EXISTS (SELECT 1 FROM visual_diffs WHERE tenancyId = :tenancyId) " +
            "AND NOT EXISTS (SELECT 1 FROM mirror_links WHERE localId = :tenancyId)",
    )
    suspend fun deleteUnusedTenancy(tenancyId: String)

    private suspend fun blockReason(inspection: LocalInspection): InspectionBlockReason? {
        if (inspection.kind == KIND_EXIT) return null
        val tenancyId = inspection.tenancyId
        if (tenancyId != null && exitCount(tenancyId) > 0) return InspectionBlockReason.HAS_EXIT
        val rooms = roomIds(inspection.id)
        val linked = rooms.isNotEmpty() && comparisonCount(rooms) + visualDiffCount(rooms) > 0
        return if (linked) InspectionBlockReason.HAS_COMPARISONS else null
    }

    @Transaction
    suspend fun planFor(inspectionId: String): InspectionRemovalPlan {
        val inspection = getInspection(inspectionId) ?: return InspectionRemovalPlan.Missing
        blockReason(inspection)?.let { return InspectionRemovalPlan.Blocked(it) }
        val manifest = manifest(inspectionId)
        return InspectionRemovalPlan.Ready(
            sealed = inspection.status == STATUS_SEALED,
            evidenceIds = evidenceIds(inspectionId),
            reportIds = manifest?.let { reports(it.id).map { report -> report.id } }.orEmpty(),
        )
    }

    // Eligibility rechecks inside the same transaction as the deletes,
    // so a stale dialog snapshot cannot authorize after an exit, a
    // comparison or a visual diff appears.
    @Transaction
    suspend fun commitRemoval(inspectionId: String): InspectionDeleteOutcome {
        val inspection = getInspection(inspectionId) ?: return InspectionDeleteOutcome.Missing
        blockReason(inspection)?.let { return InspectionDeleteOutcome.Blocked(it) }
        if (inspection.kind == KIND_EXIT) {
            deleteExitDiffs(inspectionId)
            deleteExitComparisons(inspectionId)
        }
        val manifest = manifest(inspectionId)
        if (manifest != null) deleteReports(manifest.id)
        deleteFindings(inspectionId)
        deleteEvidences(inspectionId)
        deleteSuggestions(inspectionId)
        deleteRooms(inspectionId)
        if (manifest != null) deleteManifest(inspectionId)
        deleteDetails(inspectionId)
        deleteInspection(inspectionId)
        // A Tenancy without Inspections is invisible in the app and would
        // keep its Property undeletable forever.
        inspection.tenancyId?.let { deleteUnusedTenancy(it) }
        return InspectionDeleteOutcome.Deleted
    }
}
