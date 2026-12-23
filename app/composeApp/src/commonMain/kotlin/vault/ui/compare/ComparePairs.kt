package vault.ui.compare

import vault.local.CompareTag
import vault.local.PositionPair

enum class CompareFilter { ALL, CHANGED }

// Stable across reloads, unlike the photo IDs.
internal val PositionPair.key: String get() = "$exitRoomId/${category.name}"

// Normal wear is a difference the user saw, so the filter keeps it.
internal val PositionPair.differs: Boolean get() = tag == CompareTag.CHANGED || tag == CompareTag.WEAR

// A position nobody photographed on either side has nothing to compare.
internal fun comparable(pairs: List<PositionPair>): List<PositionPair> =
    pairs.filter { it.entryEvidence != null || it.exitEvidence != null }

internal fun filtered(pairs: List<PositionPair>, filter: CompareFilter): List<PositionPair> = when (filter) {
    CompareFilter.ALL -> pairs
    CompareFilter.CHANGED -> pairs.filter { it.differs }
}

internal class RoomPairs(val roomId: String, val label: String, val pairs: List<PositionPair>)

// By Room ID: two Rooms may have the same name.
internal fun byRoom(pairs: List<PositionPair>): List<RoomPairs> =
    pairs.groupBy { it.exitRoomId }.map { (roomId, rows) -> RoomPairs(roomId, rows.first().roomLabel, rows) }
