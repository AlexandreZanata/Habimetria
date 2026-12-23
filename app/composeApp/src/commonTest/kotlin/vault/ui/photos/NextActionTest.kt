package vault.ui.photos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import vault.local.ShotCategory

class NextActionTest {
    @Test
    fun hubNamesTheFirstRoomThatStillMissesPhotos() {
        assertEquals(NextAction.AddRoom, hubAction(snapshot()))
        val living = room("sala", "Sala")
        assertEquals(NextAction.OpenRoom(living.room, started = false), hubAction(snapshot(living, room("coz", "Cozinha"))))
        val kitchen = room("coz", "Cozinha", setOf(ShotCategory.OVERVIEW))
        assertEquals(
            NextAction.OpenRoom(kitchen.room, started = true),
            hubAction(snapshot(room("sala", "Sala", allShots), kitchen)),
        )
        assertEquals(NextAction.Review, hubAction(snapshot(room("sala", "Sala", allShots))))
    }

    @Test
    fun reviewingWithGapsNeedsOnePhoto() {
        assertFalse(canReviewWithGaps(snapshot()))
        assertFalse(canReviewWithGaps(snapshot(room("sala", "Sala"))))
        assertTrue(canReviewWithGaps(snapshot(room("sala", "Sala", setOf(ShotCategory.FLOOR)))))
        // Nothing is missing: the main button already leads to the review.
        assertFalse(canReviewWithGaps(snapshot(room("sala", "Sala", allShots))))
    }

    @Test
    fun roomAsksForItsNextShotThenForTheNextRoom() {
        val kitchen = room("coz", "Cozinha")
        val started = room("sala", "Sala", setOf(ShotCategory.OVERVIEW), notApplicable = setOf(ShotCategory.WALLS))
        assertEquals(NextAction.Photograph(ShotCategory.OPENINGS), roomAction(listOf(kitchen, started), "sala"))
        val done = room("sala", "Sala", allShots)
        assertEquals(NextAction.OpenRoom(kitchen.room, started = false), roomAction(listOf(kitchen, done), "sala"))
        assertEquals(NextAction.Review, roomAction(listOf(done), "sala"))
    }

    @Test
    fun progressIsSaidInWords() {
        assertEquals("Nenhuma foto ainda", roomProgressText(room("a", "Sala")))
        assertEquals(
            "Faltam piso e teto",
            roomProgressText(room("a", "Sala", setOf(ShotCategory.OVERVIEW, ShotCategory.WALLS, ShotCategory.OPENINGS))),
        )
        assertEquals("Falta teto", roomProgressText(room("a", "Sala", allShots - ShotCategory.CEILING)))
        assertEquals("Pronto", roomProgressText(room("a", "Sala", allShots)))
        assertEquals("Pronto · 1 problema", roomProgressText(room("a", "Sala", allShots, findings = 1)))
        assertEquals("Nada para fotografar", roomProgressText(room("a", "Sala", notApplicable = allShots)))
        // A photo of a problem alone covers no shot.
        assertEquals(
            "Faltam visão geral, paredes, portas e janelas, piso e teto · 2 problemas",
            roomProgressText(room("a", "Sala", photos = 1, findings = 2)),
        )
    }
}
