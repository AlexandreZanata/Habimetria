package vault.local

import vault.local.db.Comparison
import vault.local.db.LocalEvidence
import vault.local.db.VaultDatabase

// Visual-state tags only. Never liability, never automated: the user
// confirms every tag. V1.4 may *suggest*; only the user decides.
enum class CompareTag(val serial: String) {
    NO_CHANGE("no_change"),
    CHANGED("changed"),
    WEAR("wear");

    companion object {
        fun parse(raw: String): CompareTag? = entries.firstOrNull { it.serial == raw }
    }
}

data class PositionPair(
    val entryRoomId: String,
    val exitRoomId: String,
    val roomLabel: String,
    val category: ShotCategory,
    val entryEvidence: LocalEvidence?,
    val exitEvidence: LocalEvidence?,
    val tag: CompareTag?,
)

// pairs counts every applicable position of a linked Room, with or
// without photos. tagged includes NO_CHANGE.
data class CompareSummary(val pairs: Int, val tagged: Int, val changed: Int, val wear: Int)

class CompareRepository(private val db: VaultDatabase) {
    private val guard = LocalWriteGuard(db)

    // Pairs every applicable exit position with its entry counterpart.
    // Latest photo per side wins; N/A positions are excluded on the
    // exit side; rooms without an entry link are skipped.
    suspend fun pairsForExit(exitInspectionId: String): List<PositionPair> {
        val exit = db.inspectionDao().get(exitInspectionId)
            ?: throw LocalValidationException("inspection not found")
        val entryPhotos = latestByRoom(entryInspectionOf(exit))
        val exitPhotos = latestByRoom(exit.id)
        val tags = db.comparisonDao().listForExit(exit.id)
            .associate { (it.exitRoomId to it.shotCategory) to CompareTag.parse(it.tag) }
        return db.roomDao().listForInspection(exit.id).flatMap { exitRoom ->
            val entryRoomId = exitRoom.sourceRoomId ?: return@flatMap emptyList()
            applicableCategories(exitRoom.naCategories).map { category ->
                PositionPair(
                    entryRoomId = entryRoomId,
                    exitRoomId = exitRoom.id,
                    roomLabel = exitRoom.label,
                    category = category,
                    entryEvidence = entryPhotos[entryRoomId]?.get(category),
                    exitEvidence = exitPhotos[exitRoom.id]?.get(category),
                    tag = tags[exitRoom.id to category.name],
                )
            }
        }
    }

    // A standalone exit, or one whose entry is gone, has nothing to
    // compare. Callers hide the comparison instead of showing an error.
    suspend fun hasLinkedEntry(exitInspectionId: String): Boolean =
        db.comparisonDao().hasLinkedEntry(exitInspectionId)

    // Counts over the same pairs the comparison shows, so a tag left on a
    // category that became not applicable is not counted.
    suspend fun summaryForExit(exitInspectionId: String): CompareSummary {
        if (!hasLinkedEntry(exitInspectionId)) return CompareSummary(0, 0, 0, 0)
        val tags = pairsForExit(exitInspectionId).map { it.tag }
        return CompareSummary(
            pairs = tags.size,
            tagged = tags.count { it != null },
            changed = tags.count { it == CompareTag.CHANGED },
            wear = tags.count { it == CompareTag.WEAR },
        )
    }

    private suspend fun entryInspectionOf(exit: vault.local.db.LocalInspection): String {
        val tenancyRooms = db.inspectionDao().listForTenancy(exit.tenancyId ?: throw LocalValidationException("tenancy required"))
        return tenancyRooms.firstOrNull { it.kind == "entry" }?.id
            ?: throw LocalValidationException("entry inspection not found")
    }

    private suspend fun latestByRoom(inspectionId: String): Map<String?, Map<ShotCategory, LocalEvidence>> =
        db.evidenceDao().listForInspection(inspectionId)
            .groupBy { it.roomId }
            .mapValues { latestByCategory(it.value) }

    // Tags are review notes about two sets of photos. No Manifest, Report
    // or package carries them, so they stay editable after the exit is
    // SEALED; setting and clearing follow the same rule. The exit Room must
    // exist: a tag without it would keep the entry undeletable.
    suspend fun setTag(
        tenancyId: String,
        entryRoomId: String,
        exitRoomId: String,
        category: ShotCategory,
        tag: CompareTag,
        entryEvidenceId: String? = null,
        exitEvidenceId: String? = null,
    ): Comparison = localWrite {
        guard.requireRoom(exitRoomId)
        val row = Comparison(
            id = newLocalId("cmp"), tenancyId = tenancyId,
            entryRoomId = entryRoomId, exitRoomId = exitRoomId,
            shotCategory = category.name, entryEvidenceId = entryEvidenceId,
            exitEvidenceId = exitEvidenceId, tag = tag.serial,
            createdAtDevice = deviceNowIso(),
        )
        db.comparisonDao().upsert(row)
        return@localWrite row
    }

    // Back to untagged. Clearing an untagged position is a no-op.
    suspend fun clearTag(exitRoomId: String, category: ShotCategory) {
        db.comparisonDao().delete(exitRoomId, category.name)
    }

    suspend fun tagsForTenancy(tenancyId: String): List<Comparison> =
        db.comparisonDao().listForTenancy(tenancyId)
}
