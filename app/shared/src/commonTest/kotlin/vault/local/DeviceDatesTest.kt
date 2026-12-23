package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeviceDatesTest {
    @Test
    fun calendarDateReadsDayFirst() {
        assertEquals("22/12/2026", formatIsoDate("2026-12-22"))
        assertEquals("22/12/2026", formatIsoDate(" 2026-12-22 "))
        for (unreadable in listOf(null, "", "22/12/2026", "2026-12-22T18:30:00Z", "2026-1-2", "2026-13-45", "2026-02-30")) {
            assertNull(formatIsoDate(unreadable), "$unreadable")
        }
    }

    @Test
    fun instantReadsAsTheWallClockOfTheDevice() {
        assertEquals("22/12/2026 às 14:30", formatDeviceTime("2026-12-22T18:30:00Z", -240))
        assertEquals("22/12/2026 às 18:30", formatDeviceTime("2026-12-22T18:30:00.123456Z", 0))
        assertEquals("23/12/2026 às 00:00", formatDeviceTime("2026-12-22T18:30:59Z", 330))
        // An instant that already carries an offset is the same instant.
        assertEquals("22/12/2026 às 14:30", formatDeviceTime("2026-12-22T15:30:00-03:00", -240))
    }

    @Test
    fun theDayAndTheYearFollowTheOffset() {
        assertEquals("22/12/2026", formatDeviceDate("2026-12-23T01:30:00Z", -240))
        assertEquals("23/12/2026", formatDeviceDate("2026-12-23T01:30:00Z", 0))
        assertEquals("31/12/2026", formatDeviceDate("2027-01-01T02:59:59Z", -180))
        assertEquals("01/01/2027", formatDeviceDate("2026-12-31T15:00:00Z", 540))
        assertEquals("29/02/2028", formatDeviceDate("2028-03-01T01:00:00Z", -180))
    }

    @Test
    fun unreadableInstantsReturnNullSoTheOriginalCanBeShown() {
        for (unreadable in listOf(null, "", "t", "2026-12-22", "2026-12-22T18:30:00", "2026-13-01T00:00:00Z", "+99999-01-01T00:00:00Z", "0000-06-01T10:00:00Z", "-0001-06-01T10:00:00Z")) {
            assertNull(formatDeviceTime(unreadable, -240), "$unreadable")
            assertNull(formatDeviceDate(unreadable, -240), "$unreadable")
        }
    }

    @Test
    fun calendarPickerValuesSurviveARoundTrip() {
        for (day in listOf("1970-01-01", "2026-12-22", "2028-02-29", "1969-12-31")) {
            assertEquals(day, isoDateFromUtcMillis(utcMillisFromIsoDate(day)!!))
        }
        assertEquals("2026-12-22", isoDateFromUtcMillis(utcMillisFromIsoDate("2026-12-22")!! + 86_399_999))
        for (invalid in listOf("2026-02-30", "2026-13-01", "22/12/2026", "")) assertNull(utcMillisFromIsoDate(invalid), invalid)
    }
}
