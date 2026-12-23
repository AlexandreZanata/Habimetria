package vault.nav

import vault.local.NavigationProgress
import kotlin.test.Test
import kotlin.test.assertEquals

private val alive = RestoreFacts(
    inspectionExists = true,
    inspectionSealed = false,
    roomExists = true,
    propertyExists = true,
)
private val photos = Route.Rooms("i1")
private val room = Route.Room("i1", "r1", "Sala")
private val property = listOf(Route.Home, Route.Properties, Route.PropertyDetail("p1"))

class RestoreTrailTest {

    @Test
    fun everyJourneyPlaceSurvivesARestart() {
        listOf(
            listOf(Route.Home),
            listOf(Route.Home, Route.Settings),
            property,
            listOf(Route.Home, photos),
            listOf(Route.Home, photos, room),
            listOf(Route.Home, photos, Route.Review("i1")),
            listOf(Route.Home, photos, Route.Review("i1"), Route.ReportData("i1")),
            property + photos + room,
        ).forEach { assertEquals(it, trailFor(progressOf(it), alive)) }
    }

    @Test
    fun typedAnswersDecideWhetherTheWizardReopens() {
        listOf(
            listOf(Route.Home, Route.NewInspection()),
            listOf(Route.Home, Route.NewInspection("p1")),
            property + Route.NewInspection("p1"),
        ).forEach {
            assertEquals(it, trailFor(progressOf(it), alive, keepWizard = true))
            assertEquals(it.dropLast(1), trailFor(progressOf(it), alive))
        }
    }

    @Test
    fun sealedRestoreNeverOpensAnEditor() {
        val sealed = alive.copy(inspectionSealed = true)
        listOf(photos, room, Route.Review("i1"), Route.ReportData("i1")).forEach {
            assertEquals(
                listOf(Route.Home, Route.Concluded("i1")),
                trailFor(progressOf(listOf(Route.Home, it)), sealed),
            )
        }
    }

    @Test
    fun removedTargetsFallBackToTheirList() {
        val journey = progressOf(listOf(Route.Home, photos, room))
        assertEquals(listOf(Route.Home), trailFor(journey, alive.copy(inspectionExists = false)))
        assertEquals(listOf(Route.Home, photos), trailFor(journey, alive.copy(roomExists = false)))
        assertEquals(
            listOf(Route.Home, Route.Properties),
            trailFor(progressOf(property), alive.copy(propertyExists = false)),
        )
    }

    @Test
    fun filesFromOlderVersionsStillOpen() {
        assertEquals(listOf(Route.Home), trailFor(NavigationProgress(), alive))
        assertEquals(listOf(Route.Home, photos), trailFor(NavigationProgress("i1"), alive))
        assertEquals(property, trailFor(NavigationProgress(propertyId = "p1"), alive))
        listOf("inspections", "reports", "settings").forEach {
            assertEquals(
                listOf(Route.Home, photos, room),
                trailFor(NavigationProgress("i1", "r1", "Sala", it), alive),
            )
        }
    }
}
