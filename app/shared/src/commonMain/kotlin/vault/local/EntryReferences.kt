package vault.local

import vault.local.db.LocalEvidence
import vault.local.db.VaultDatabase

// Entry photos shown beside the exit checklist, one per category. The
// link is the Room copied from the entry; a Room added later or a
// standalone exit has none and gets an empty map.
class EntryReferenceRepository(private val db: VaultDatabase) {
    suspend fun entryReferencesFor(exitRoomId: String): Map<ShotCategory, LocalEvidence> {
        val entryRoomId = db.roomDao().get(exitRoomId)?.sourceRoomId ?: return emptyMap()
        return latestByCategory(db.evidenceDao().listForRoom(entryRoomId))
    }
}

// One rule for the checklist and the comparison: the latest photo of a
// category wins. Photos without a category (problem photos) never pair.
internal fun latestByCategory(evidences: List<LocalEvidence>): Map<ShotCategory, LocalEvidence> {
    val result = mutableMapOf<ShotCategory, LocalEvidence>()
    for (evidence in evidences) {
        val category = ShotCategory.parse(evidence.shotCategory) ?: continue
        val current = result[category]
        if (current == null || evidence.sequence > current.sequence) result[category] = evidence
    }
    return result
}
