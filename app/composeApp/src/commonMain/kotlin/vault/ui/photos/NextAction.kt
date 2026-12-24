package vault.ui.photos

import vault.local.JourneySnapshot
import vault.local.RoomProgress
import vault.local.ShotCategory
import vault.local.db.LocalRoom
import vault.local.nextShot
import vault.ui.Strings

// The single pinned action of the Room list and of one Room.
internal sealed interface NextAction {
    data object AddRoom : NextAction

    // `started` means the Room already has a photo, so this continues it.
    data class OpenRoom(val room: LocalRoom, val started: Boolean) : NextAction
    data class Photograph(val shot: ShotCategory) : NextAction
    data object Review : NextAction
}

// From the Room list: the first Room that still misses a shot.
internal fun hubAction(snapshot: JourneySnapshot): NextAction {
    if (snapshot.rooms.isEmpty()) return NextAction.AddRoom
    val next = snapshot.rooms.firstOrNull { it.room.id == snapshot.nextRoomId } ?: return NextAction.Review
    return NextAction.OpenRoom(next.room, started = next.photoCount > 0)
}

// Suggested shots never block: with one photo the user may move on.
internal fun canReviewWithGaps(snapshot: JourneySnapshot): Boolean =
    snapshot.photoCount > 0 && hubAction(snapshot) is NextAction.OpenRoom

// Inside a Room: its next missing shot, then the next unfinished Room.
internal fun roomAction(rooms: List<RoomProgress>, roomId: String): NextAction {
    val next = nextShot(rooms, roomId) ?: return NextAction.Review
    if (next.roomId == roomId) return NextAction.Photograph(next.category)
    val room = rooms.first { it.room.id == next.roomId }
    return NextAction.OpenRoom(room.room, started = room.photoCount > 0)
}

// "Faltam piso e teto", "Pronto · 1 problema". Never a percentage.
internal fun roomProgressText(progress: RoomProgress): String {
    val state = when {
        progress.photoCount == 0 && progress.missing.isEmpty() -> PhotosStrings.nothingToPhotograph
        progress.photoCount == 0 -> PhotosStrings.noPhotos
        progress.missing.isEmpty() -> PhotosStrings.ready
        else -> Strings.missing(progress.missing)
    }
    return if (progress.findingCount == 0) state else "$state · ${Strings.problems(progress.findingCount)}"
}
