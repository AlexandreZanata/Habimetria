package vault.nav

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val sala = Route.Room("i1", "r1", "Sala")
private val cozinha = Route.Room("i1", "r2", "Cozinha")
private val photos = Route.Rooms("i1")
private val review = Route.Review("i1")

class NavigatorTest {

    @Test
    fun backGoesUpOneLevelInsteadOfReplayingRooms() {
        val nav = VaultNavigator()
        nav.navigate(Route.NewInspection())
        nav.navigate(photos)
        nav.navigate(sala)
        nav.navigate(cozinha)
        nav.navigate(sala)
        assertEquals(listOf(Route.Home, photos, sala), nav.stack.value)

        assertTrue(nav.back())
        assertEquals(photos, nav.current)
        assertTrue(nav.back())
        assertEquals(Route.Home, nav.current)
        assertFalse(nav.back())
        assertFalse(nav.canGoBack.value)
    }

    @Test
    fun reviewSitsAbovePhotosAndReportDataReturnsToItsOpener() {
        val nav = VaultNavigator()
        nav.navigate(sala)
        nav.navigate(review)
        assertEquals(listOf(Route.Home, photos, review), nav.stack.value)
        nav.navigate(Route.ReportData("i1", "CITY"))
        nav.back()
        assertEquals(review, nav.current)

        nav.navigate(photos)
        nav.navigate(Route.ReportData("i1"))
        nav.back()
        assertEquals(photos, nav.current)
    }

    @Test
    fun concludingRemovesEveryEditingEntry() {
        val nav = VaultNavigator()
        nav.navigate(sala)
        nav.navigate(review)
        nav.navigate(Route.Concluded("i1"))
        assertEquals(listOf(Route.Home, Route.Concluded("i1")), nav.stack.value)
        nav.navigate(Route.ConcludedPhotos("i1"))
        nav.back()
        assertEquals(Route.Concluded("i1"), nav.current)
        nav.back()
        assertEquals(Route.Home, nav.current)
    }

    @Test
    fun journeyOpenedFromAPropertyReturnsToIt() {
        val nav = VaultNavigator()
        nav.selectDestination(Route.Properties)
        nav.navigate(Route.PropertyDetail("p1"))
        nav.navigate(Route.NewInspection("p1"))
        nav.navigate(sala)
        nav.leaveJourney()
        assertEquals(Route.PropertyDetail("p1"), nav.current)
        assertEquals(Route.Properties, nav.stack.value.destination())
    }

    @Test
    fun anotherInspectionReplacesTheCurrentOne() {
        val nav = VaultNavigator()
        nav.navigate(Route.Concluded("entry"))
        nav.navigate(Route.Rooms("exit"))
        assertEquals(listOf(Route.Home, Route.Rooms("exit")), nav.stack.value)
    }

    @Test
    fun tabsStayBoundedAndReturnToTheHomeList() {
        val nav = VaultNavigator()
        val roots = listOf(Route.Properties, Route.Settings, Route.Home)
        repeat(50) { nav.selectDestination(roots[it % roots.size]) }
        nav.selectDestination(Route.Settings)
        nav.navigate(Route.Privacy)
        nav.selectDestination(Route.Settings)
        assertEquals(listOf(Route.Home, Route.Settings), nav.stack.value)
        nav.back()
        assertEquals(Route.Home, nav.current)
    }

    @Test
    fun aSettingsPageReturnsToSettingsAndIsNotReopenedByARestart() {
        val nav = VaultNavigator()
        nav.selectDestination(Route.Settings)
        nav.navigate(Route.GoogleDrive)
        assertEquals(Route.Settings, nav.stack.value.destination())
        assertFalse(Route.GoogleDrive.isDestinationRoot() || Route.GoogleDrive.inJourney())
        assertEquals(Destinations.SETTINGS, progressOf(nav.stack.value).destination)
        nav.back()
        assertEquals(Route.Settings, nav.current)
    }

    @Test
    fun aRouteNeverAppearsTwice() {
        val nav = VaultNavigator()
        nav.navigate(Route.Concluded("i1"))
        nav.navigate(Route.Occurrences("p1", "i1"))
        nav.navigate(Route.PropertyDetail("p1"))
        nav.navigate(Route.Occurrences("p1", "i1"))
        assertEquals(
            listOf(Route.Home, Route.Concluded("i1"), Route.Occurrences("p1", "i1")),
            nav.stack.value,
        )
    }

    @Test
    fun screenHandlesBackBeforeTheStack() {
        val nav = VaultNavigator()
        var question = 1
        val handler = nav.handleBack { (question > 0).also { if (it) question-- } }
        assertTrue(nav.canGoBack.value)
        nav.navigate(Route.NewInspection())
        assertTrue(nav.back())
        assertEquals(Route.NewInspection(), nav.current)
        assertTrue(nav.back())
        assertEquals(Route.Home, nav.current)
        handler.remove()
        assertFalse(nav.canGoBack.value)
    }

    @Test
    fun removedTargetsLeaveTheStack() {
        val nav = VaultNavigator()
        nav.selectDestination(Route.Properties)
        nav.navigate(Route.PropertyDetail("p1"))
        nav.navigate(Route.Concluded("i1"))
        nav.forgetInspection("i1")
        assertEquals(Route.PropertyDetail("p1"), nav.current)
        nav.forgetProperty("p1")
        assertEquals(Route.Properties, nav.current)
    }

    @Test
    fun destinationCodesOpenRetiredTabsOnTheHomeList() {
        listOf(Route.Home, Route.Properties, Route.Settings).forEach {
            assertEquals(it, Destinations.rootFor(Destinations.codeFor(it)))
        }
        listOf("", "inspections", "reports", "unknown").forEach {
            assertEquals(Route.Home, Destinations.rootFor(it))
        }
    }
}
