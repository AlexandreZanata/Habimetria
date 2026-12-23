package vault.local

import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceLocalDateTest {
    // Late evening in Brazil is already the next day in UTC; the Report must
    // print the day the user was there.
    @Test
    fun theDayIsTheOneOnTheDeviceNotInUtc() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Cuiaba"))
            assertEquals("2026-12-22", deviceLocalDate("2026-12-23T01:30:00.123Z"))
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            assertEquals("2026-12-23", deviceLocalDate("2026-12-22T20:00:00Z"))
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
