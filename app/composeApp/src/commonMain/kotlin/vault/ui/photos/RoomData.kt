package vault.ui.photos

import vault.local.CompareTag
import vault.local.FindingRow
import vault.local.JourneySnapshot
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.RoomProgress
import vault.local.STATUS_SEALED
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.local.db.LocalRoom
import vault.local.parseNaCategories

// Everything the Room screen shows, read in one go.
internal class RoomData(
    val snapshot: JourneySnapshot,
    val progress: RoomProgress,
    val photos: RoomPhotos,
    val problems: List<FindingRow>,
    // Only for a Room copied from the entry.
    val entryPhotos: Map<ShotCategory, LocalEvidence>,
    val tags: Map<ShotCategory, CompareTag>,
) {
    val room: LocalRoom get() = progress.room
    val sealed: Boolean get() = snapshot.inspection.status == STATUS_SEALED
    val linkedToEntry: Boolean get() = room.sourceRoomId != null

    fun problemsOf(photoId: String): List<FindingRow> = problems.filter { it.evidenceId == photoId }
}

internal suspend fun LocalSession.roomData(inspectionId: String, roomId: String): RoomData {
    val snapshot = journey.snapshot(inspectionId) ?: throw LocalValidationException("inspection not found")
    val progress = snapshot.rooms.firstOrNull { it.room.id == roomId } ?: throw LocalValidationException("room not found")
    return RoomData(
        snapshot = snapshot,
        progress = progress,
        photos = RoomPhotos(repository.evidencesForRoom(roomId)),
        problems = findings.forRoom(roomId),
        entryPhotos = entryReferences.entryReferencesFor(roomId),
        tags = tagsOf(progress.room, snapshot.inspection.tenancyId),
    )
}

private suspend fun LocalSession.tagsOf(room: LocalRoom, tenancyId: String?): Map<ShotCategory, CompareTag> {
    if (room.sourceRoomId == null || tenancyId == null) return emptyMap()
    return compare.tagsForTenancy(tenancyId).filter { it.exitRoomId == room.id }.mapNotNull { row ->
        val shot = ShotCategory.parse(row.shotCategory) ?: return@mapNotNull null
        CompareTag.parse(row.tag)?.let { shot to it }
    }.toMap()
}

// Starts from the stored choices, not from the ones on screen, so two
// quick taps on two shots keep both.
internal suspend fun LocalSession.setApplicable(room: LocalRoom, shot: ShotCategory, applicable: Boolean) {
    val stored = repository.roomsFor(room.inspectionId).firstOrNull { it.id == room.id }
        ?: throw LocalValidationException("room not found")
    val now = parseNaCategories(stored.naCategories)
    repository.setRoomNotApplicable(room.id, if (applicable) now - shot else now + shot)
}

// Null clears the answer; the question can always be left open.
internal suspend fun LocalSession.answerChange(data: RoomData, shot: ShotCategory, tag: CompareTag?) {
    val tenancyId = data.snapshot.inspection.tenancyId ?: return
    val entryRoomId = data.room.sourceRoomId ?: return
    if (tag == null) return compare.clearTag(data.room.id, shot)
    compare.setTag(
        tenancyId, entryRoomId, data.room.id, shot, tag,
        entryEvidenceId = data.entryPhotos[shot]?.id,
        exitEvidenceId = data.photos.latest(shot)?.id,
    )
}
