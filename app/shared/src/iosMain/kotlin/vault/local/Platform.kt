package vault.local

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.localTimeZone
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUUID

@OptIn(ExperimentalForeignApi::class)
actual fun newLocalId(prefix: String): String =
    prefix + "_" + NSUUID.UUID().UUIDString.replace("-", "").take(12)

@OptIn(ExperimentalForeignApi::class)
actual fun deviceNowIso(): String {
    // Always UTC and Gregorian: NSDateFormatter would follow the 12-hour
    // clock and the calendar chosen in the phone settings.
    return NSISO8601DateFormatter().stringFromDate(NSDate())
}

@OptIn(ExperimentalForeignApi::class)
actual fun deviceUtcOffsetMinutes(): Int = (NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate()) / 60).toInt()
