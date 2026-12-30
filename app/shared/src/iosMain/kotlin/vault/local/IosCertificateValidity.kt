package vault.local

import kotlin.time.Clock
import kotlin.time.Instant

// Only a device clock comparison. Trust, revocation and certified time are
// reported independently by certificateStatus, exactly as on Android.
actual fun certificateDeviceValidity(validFromIso: String, validUntilIso: String): Pair<Boolean, Boolean> {
    val now = Clock.System.now()
    return (now > Instant.parse(validUntilIso)) to (now < Instant.parse(validFromIso))
}
