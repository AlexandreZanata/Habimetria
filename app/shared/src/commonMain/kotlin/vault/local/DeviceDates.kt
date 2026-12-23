package vault.local

import kotlin.time.Instant

private const val MINUTE_MS = 60_000L
private const val DAY_MS = 86_400_000L

// Second day of year 1, so no time zone reaches a year that prints with
// another number of digits.
private const val FIRST_READABLE_MS = -DAY_MS * 719_161
private val isoDate = Regex("""(\d{4})-(\d{2})-(\d{2})""")

// Dates people read, in the app and in the PDF. Stored values stay ISO;
// anything unreadable returns null so callers can show the original.

// 2026-12-22 to 22/12/2026. A day that no calendar has is unreadable.
fun formatIsoDate(value: String?): String? {
    val text = value?.trim().orEmpty()
    if (utcMillisFromIsoDate(text) == null) return null
    val (year, month, day) = text.split('-')
    return "$day/$month/$year"
}

// UTC device instant to the wall clock of the device: 22/12/2026.
fun formatDeviceDate(iso: String?, offsetMinutes: Int): String? =
    wallClock(iso, offsetMinutes)?.let { formatIsoDate(it.substring(0, 10)) }

// 22/12/2026 às 14:30
fun formatDeviceTime(iso: String?, offsetMinutes: Int): String? =
    wallClock(iso, offsetMinutes)?.let { "${formatIsoDate(it.substring(0, 10))} às ${it.substring(11, 16)}" }

fun isoDateFromUtcMillis(millis: Long): String = Instant.fromEpochMilliseconds(millis).toString().substring(0, 10)

fun utcMillisFromIsoDate(value: String): Long? =
    if (isoDate.matches(value)) parseInstant("${value}T00:00:00Z") else null

private fun wallClock(iso: String?, offsetMinutes: Int): String? =
    parseInstant(iso)?.let { Instant.fromEpochMilliseconds(it + offsetMinutes * MINUTE_MS).toString() }

private fun parseInstant(iso: String?): Long? = try {
    iso?.let { Instant.parse(it).toEpochMilliseconds() }?.takeIf { it in FIRST_READABLE_MS..DAY_MS * 2_900_000 }
} catch (_: IllegalArgumentException) {
    null
}
