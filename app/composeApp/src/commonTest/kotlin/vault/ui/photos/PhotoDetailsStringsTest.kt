package vault.ui.photos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhotoDetailsStringsTest {
    private val base = photo("ev1")

    @Test
    fun timeAndPlaceAreWhatThePhoneInformed() {
        val lines = PhotoDetailsStrings.lines(
            base.copy(
                deviceUtcOffsetMinutes = -240, latitude = -15.6, longitude = -56.1, accuracyM = 5.4f, locationStatus = "PRECISE",
            ),
            deviceOffsetMinutes = 0,
        )
        assertEquals("Tirada em 22/12/2026 às 14:30, hora informada pelo celular.", lines[0])
        assertEquals("Localização informada pelo celular, com margem de cerca de 5 m.", lines[1])
        assertEquals(2, lines.size)
    }

    @Test
    fun missingPositionSaysWhyWithoutCodes() {
        val texts = listOf("DENIED", "DISABLED", "UNAVAILABLE", "SOMETHING").map { status ->
            PhotoDetailsStrings.lines(base.copy(locationStatus = status, isMocked = true), 0).joinToString(" ").also {
                assertFalse(status in it, it)
                assertFalse("simulada" in it, it)
            }
        }
        assertEquals(3, texts.distinct().size)
    }

    @Test
    fun oldOrSimulatedPositionIsSaid() {
        val lines = PhotoDetailsStrings.lines(
            base.copy(latitude = 1.0, longitude = 1.0, locationStatus = "APPROXIMATE", fixAgeMs = 12 * 60_000L, mockSignal = "MOCKED"),
            0,
        )
        assertTrue(lines.any { "aproximada" in it })
        assertTrue(lines.any { "12 minutos antes" in it })
        assertTrue(lines.any { "simulada" in it })
    }
}
