package vault.ui.compare

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import vault.local.CompareTag
import vault.local.PositionPair
import vault.local.ShotCategory
import vault.ui.photos.photo
import kotlin.test.Test
import kotlin.test.assertEquals

class ComparePairsTest {
    private fun pair(room: String, shot: ShotCategory, tag: CompareTag? = null, entry: Boolean = true, exit: Boolean = true) = PositionPair(
        entryRoomId = "entry-$room", exitRoomId = room, roomLabel = "Quarto", category = shot,
        entryEvidence = if (entry) photo("e-$room") else null, exitEvidence = if (exit) photo("s-$room") else null, tag = tag,
    )

    @Test
    fun onlyWhatChangedKeepsWearAndChanges() {
        val pairs = listOf(
            pair("a", ShotCategory.OVERVIEW), pair("a", ShotCategory.WALLS, CompareTag.NO_CHANGE),
            pair("a", ShotCategory.FLOOR, CompareTag.WEAR), pair("b", ShotCategory.FLOOR, CompareTag.CHANGED),
        )
        assertEquals(pairs, filtered(pairs, CompareFilter.ALL))
        assertEquals(listOf("a/FLOOR", "b/FLOOR"), filtered(pairs, CompareFilter.CHANGED).map { it.key })
    }

    @Test
    fun aPairWithOnePhotoIsStillShownAndAnEmptyOneIsNot() {
        val pairs = listOf(
            pair("a", ShotCategory.OVERVIEW, entry = false), pair("a", ShotCategory.WALLS, exit = false),
            pair("a", ShotCategory.FLOOR, entry = false, exit = false),
        )
        assertEquals(listOf("a/OVERVIEW", "a/WALLS"), comparable(pairs).map { it.key })
    }

    @Test
    fun roomsWithTheSameNameStayApart() {
        val groups = byRoom(listOf(pair("a", ShotCategory.OVERVIEW), pair("a", ShotCategory.FLOOR), pair("b", ShotCategory.OVERVIEW)))
        assertEquals(listOf("a" to 2, "b" to 1), groups.map { it.roomId to it.pairs.size })
    }

    @Test
    fun anEnlargedPhotoCannotBeDraggedAway() {
        val box = Size(100f, 200f)
        assertEquals(Offset.Zero, clampPan(Offset(40f, -40f), box, 1f))
        assertEquals(Offset(50f, -100f), clampPan(Offset(400f, -400f), box, 2f))
        assertEquals(Offset(10f, 20f), clampPan(Offset(10f, 20f), box, 2f))
    }
}
