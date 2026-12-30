package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocationTest {

    @Test
    fun unavailableTrackerNeverFabricatesCoordinates() = runTest {
        val claim = UnavailableTracker().lastClaim()
        assertEquals(LocationStatus.UNAVAILABLE, claim.status)
        assertNull(claim.latitude)
        assertNull(claim.longitude)
        assertFalse(isStaleClaim(claim.copy(fixAgeMs = 1_000)))
    }

    @Test
    fun bothPermissionAndTheReportedRadiusDeterminePrecision() {
        assertEquals(LocationStatus.PRECISE, fixStatus(true, 100f))
        assertEquals(LocationStatus.APPROXIMATE, fixStatus(true, 100.01f))
        assertEquals(LocationStatus.APPROXIMATE, fixStatus(true, 101f))
        assertEquals(LocationStatus.APPROXIMATE, fixStatus(false, 1f))
        assertEquals(LocationStatus.APPROXIMATE, fixStatus(false, null))
        assertEquals(LocationStatus.PRECISE, fixStatus(true, null))
    }

    @Test
    fun futureAndInvalidFixesNeverClaimZeroAge() {
        assertEquals(0L, fixAgeMillis(0.0))
        assertEquals(1_234L, fixAgeMillis(1_234.9))
        for (age in listOf(-0.001, -10_000.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.MAX_VALUE)) {
            assertNull(fixAgeMillis(age))
        }
    }

    @Test
    fun stalePolicyFlagsOldAndMissingAges() {
        val fresh = LocationClaim(1.0, 2.0, 5f, 5_000, "gps", "fine", LocationStatus.PRECISE)
        assertFalse(isStaleClaim(fresh))
        assertFalse(isStaleClaim(fresh.copy(fixAgeMs = fixAgeMillis(30_000.0))))
        assertTrue(isStaleClaim(fresh.copy(fixAgeMs = fixAgeMillis(30_001.0))))
        assertTrue(isStaleClaim(fresh.copy(fixAgeMs = null)))
    }

    @Test
    fun preciseWithoutCoordinatesIsRejected() {
        assertFailsWith<LocalValidationException> {
            LocationClaim(null, null, 5f, 0, "gps", "fine", LocationStatus.PRECISE).validate()
        }
        assertFailsWith<LocalValidationException> {
            LocationClaim(1.0, null, 5f, 0, "gps", "fine", LocationStatus.APPROXIMATE).validate()
        }
        // Denied/unavailable legitimately carry nulls.
        LocationClaim(null, null, null, null, null, null, LocationStatus.DENIED).validate()
        LocationClaim(null, null, null, null, null, null, LocationStatus.UNAVAILABLE).validate()
    }
}
