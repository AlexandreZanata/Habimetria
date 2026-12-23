package vault.ui.start

import vault.local.MAX_ROOM_LABEL
import vault.local.nextRoomLabel

sealed interface RoomNameProblem {
    data object Empty : RoomNameProblem
    data object TooLong : RoomNameProblem

    // The same name with another case or accent; `free` is still available.
    data class Taken(val free: String) : RoomNameProblem
}

// What stops this name, or null. Two Rooms with one name could not be told
// apart in the photos or in the PDF.
internal fun roomNameProblem(name: String, existing: List<String>): RoomNameProblem? {
    val clean = name.trim()
    if (clean.isEmpty()) return RoomNameProblem.Empty
    if (clean.length > MAX_ROOM_LABEL) return RoomNameProblem.TooLong
    val free = nextRoomLabel(clean, existing)
    return if (free == clean) null else RoomNameProblem.Taken(free)
}

// The other names an edited Room must differ from: all but one occurrence
// of its own.
internal fun namesExcept(own: String, existing: List<String>): List<String> {
    val index = existing.indexOf(own)
    return if (index < 0) existing else existing.filterIndexed { at, _ -> at != index }
}
