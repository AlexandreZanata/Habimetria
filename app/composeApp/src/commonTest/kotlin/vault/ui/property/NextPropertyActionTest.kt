package vault.ui.property

import kotlin.test.Test
import kotlin.test.assertEquals
import vault.local.InspectionCard

class NextPropertyActionTest {
    private fun next(vararg cards: InspectionCard, archived: Boolean = false): String =
        when (val action = nextPropertyAction(propertyTimeline(cards.toList()), archived)) {
            is PropertyAction.Continue -> "continue ${action.card.inspection.id}"
            is PropertyAction.StartExit -> "exit ${action.rental.id}"
            PropertyAction.NewInspection -> "new"
            PropertyAction.Restore -> "restore"
        }

    @Test
    fun anEmptyPropertyStartsAnInspection() {
        assertEquals("new", next())
        assertEquals("restore", next(archived = true))
    }

    @Test
    fun somethingUnfinishedAlwaysComesFirst() {
        assertEquals("continue entry-a-1", next(entry("a", 1, sealed = false)))
        assertEquals("continue exit-a-9", next(entry("a", 1), exit("a", 9, sealed = false)))
        assertEquals("continue technical-null-3", next(entry("a", 1), technical(3, sealed = false)))
        assertEquals("continue exit-x-2", next(exit("x", 2, sealed = false)))
    }

    @Test
    fun theLatestOfTwoDraftsIsContinued() {
        assertEquals("continue technical-null-5", next(entry("a", 1, sealed = false), technical(5, sealed = false)))
    }

    @Test
    fun aDraftOfAnArchivedPropertyCanStillBeContinued() {
        assertEquals("continue entry-a-1", next(entry("a", 1, sealed = false), archived = true))
    }

    @Test
    fun aConcludedEntryWithoutExitAsksForTheExit() {
        assertEquals("exit a", next(entry("a", 1)))
        assertEquals("exit a", next(entry("a", 1), technical(7)))
        assertEquals("exit b", next(entry("a", 1), exit("a", 5), entry("b", 8)))
    }

    @Test
    fun anArchivedPropertyIsRestoredBeforeTheExit() {
        assertEquals("restore", next(entry("a", 1), archived = true))
        assertEquals("restore", next(entry("a", 1), exit("a", 5), archived = true))
    }

    @Test
    fun aFinishedRentalLeadsToANewInspection() {
        assertEquals("new", next(entry("a", 1), exit("a", 5)))
        assertEquals("new", next(exit("x", 5)))
        assertEquals("new", next(technical(5)))
    }

    @Test
    fun anOldRentalWithoutExitDoesNotHoldBackTheCurrentOne() {
        assertEquals("new", next(entry("old", 1), entry("now", 5), exit("now", 9)))
        assertEquals("exit now", next(entry("old", 1), entry("now", 5)))
    }

    // Done after the current entry began, it still belongs to the old rental.
    @Test
    fun aLateExitOfAnOldRentalDoesNotHideTheCurrentOne() {
        assertEquals("exit now", next(entry("old", 1), entry("now", 5), exit("old", 9)))
    }
}
