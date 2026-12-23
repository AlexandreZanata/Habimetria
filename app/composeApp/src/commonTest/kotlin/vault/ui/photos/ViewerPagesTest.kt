package vault.ui.photos

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import vault.local.validDisplayRotation

class ViewerPagesTest {
    @Test
    fun deletingShowsTheNextPhotoOrTheNewLastOne() {
        assertEquals(0, pageAfterDeletion(count = 3, index = 0))
        assertEquals(1, pageAfterDeletion(count = 3, index = 1))
        assertEquals(1, pageAfterDeletion(count = 3, index = 2))
        assertEquals(0, pageAfterDeletion(count = 2, index = 1))
        assertNull(pageAfterDeletion(count = 1, index = 0))
    }

    @Test
    fun turningAlwaysGivesAValidRotation() {
        assertEquals(listOf(90, 180, 270, 0), listOf(0, 90, 180, 270).map(::nextRotation))
        listOf(-90, 45, 360, 450).forEach { assertTrue(validDisplayRotation(nextRotation(it)), "$it") }
    }

    @Test
    fun enlargedPhotoStaysOnTheScreen() {
        val size = IntSize(100, 200)
        assertEquals(Offset.Zero, boundedPan(Offset(30f, 30f), 1f, size))
        assertEquals(Offset(50f, -100f), boundedPan(Offset(400f, -400f), 2f, size))
        assertEquals(Offset(10f, 20f), boundedPan(Offset(10f, 20f), 2f, size))
    }
}
