package vault.ui.concluded

import vault.local.FindingRow
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.local.db.LocalRoom
import vault.ui.photos.PhotosStrings

// One Room of a concluded Inspection. `id` is null for photos of older
// versions of the app that were never put in a Room.
internal class ConcludedRoom(val id: String?, val label: String, val photos: List<LocalEvidence>, val problems: List<FindingRow>) {
    fun problemsOf(photoId: String): List<FindingRow> = problems.filter { it.evidenceId == photoId }
}

// Rooms in their own order; photos by shot and then as they were taken, as
// the user was guided to take them.
internal fun concludedRooms(rooms: List<LocalRoom>, photos: List<LocalEvidence>, problems: List<FindingRow>): List<ConcludedRoom> {
    val known = rooms.map { it.id }.toSet()
    val order = compareBy<LocalEvidence>({ ShotCategory.parse(it.shotCategory)?.ordinal ?: Int.MAX_VALUE }, { it.sequence })
    val inRooms = rooms.map { room ->
        ConcludedRoom(
            room.id, room.label,
            photos.filter { it.roomId == room.id }.sortedWith(order),
            problems.filter { it.roomId == room.id },
        )
    }
    val loose = photos.filter { it.roomId !in known }.sortedWith(order)
    return if (loose.isEmpty()) inRooms else inRooms + ConcludedRoom(null, PhotosStrings.withoutRoom, loose, emptyList())
}

internal suspend fun concludedRooms(session: LocalSession, inspectionId: String): List<ConcludedRoom> = concludedRooms(
    session.repository.roomsFor(inspectionId),
    session.repository.evidencesFor(inspectionId),
    session.findings.findingRows(inspectionId),
)
