package vault.ui.photos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import vault.local.ShotCategory

class RoomPhotosTest {
    private val photos = RoomPhotos(
        listOf(
            photo("close", null, sequence = 1),
            photo("floor2", ShotCategory.FLOOR, sequence = 4),
            photo("floor1", ShotCategory.FLOOR, sequence = 2),
            photo("door", ShotCategory.OVERVIEW, sequence = 3),
        ),
    )

    @Test
    fun viewerFollowsTheChecklistAndEndsWithProblemPhotos() {
        assertEquals(listOf("door", "floor1", "floor2", "close"), photos.ids)
        assertEquals(listOf("close"), photos.others.map { it.id })
    }

    @Test
    fun comparisonUsesTheLatestPhotoOfAShot() {
        assertEquals("floor2", photos.latest(ShotCategory.FLOOR)?.id)
        assertNull(photos.latest(ShotCategory.CEILING))
        assertEquals("door", photos.find("door")?.id)
        assertNull(photos.find("gone"))
        assertNull(photos.find(null))
    }
}
