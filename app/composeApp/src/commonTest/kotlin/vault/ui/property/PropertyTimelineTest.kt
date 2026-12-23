package vault.ui.property

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import vault.local.KIND_ENTRY

class PropertyTimelineTest {
    @Test
    fun entryAndExitOfOneTenancyFormOneRental() {
        val timeline = propertyTimeline(listOf(exit("a", 9), entry("a", 1)))
        val rental = timeline.rentals.single()
        assertEquals("entry-a-1", rental.entry?.inspection?.id)
        assertEquals(listOf("exit-a-9"), rental.exits.map { it.inspection.id })
        assertTrue(timeline.technical.isEmpty())
    }

    @Test
    fun rentalsAreOrderedByWhenTheyBegan() {
        val timeline = propertyTimeline(listOf(exit("old", 9), entry("now", 5), entry("old", 1)))
        assertEquals(listOf("now", "old"), timeline.rentals.map { it.id })
    }

    @Test
    fun technicalInspectionsStayApartNewestFirst() {
        val timeline = propertyTimeline(listOf(technical(2), entry("a", 3), technical(6)))
        assertEquals(listOf("technical-null-6", "technical-null-2"), timeline.technical.map { it.inspection.id })
        assertEquals(1, timeline.rentals.size)
    }

    @Test
    fun everyInspectionStaysListed() {
        val cards = listOf(entry("a", 1), entry("a", 2), exit("a", 5), exit("x", 6), technical(7))
        assertEquals(cards.map { it.inspection.id }.toSet(), propertyTimeline(cards).inspections.map { it.inspection.id }.toSet())
    }

    @Test
    fun onlyTheFirstEntryDecidesAboutTheExit() {
        assertFalse(propertyTimeline(listOf(entry("a", 1, sealed = false), entry("a", 2))).rentals.single().awaitsExit)
        assertTrue(propertyTimeline(listOf(entry("a", 1), entry("a", 2, sealed = false))).rentals.single().awaitsExit)
    }

    @Test
    fun anExitAloneHasNoEntryAndAsksForNothing() {
        val rental = propertyTimeline(listOf(exit("x", 5))).rentals.single()
        assertNull(rental.entry)
        assertFalse(rental.awaitsExit)
    }

    @Test
    fun anEntryWithoutTenancyIsShownButCannotStartAnExit() {
        val rental = propertyTimeline(listOf(card(KIND_ENTRY, null, 4, sealed = true))).rentals.single()
        assertEquals(1, rental.entries.size)
        assertFalse(rental.awaitsExit)
    }

    @Test
    fun comparisonExistsOnlyForALinkedExit() {
        val cards = listOf(entry("a", 1), exit("a", 5))
        assertNull(propertyTimeline(cards).rentals.single().comparableExitId)
        assertEquals("exit-a-5", propertyTimeline(cards, setOf("exit-a-5")).rentals.single().comparableExitId)
    }
}
