package vault.local

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreLocation.*
import platform.CoreLocation.CLAccuracyAuthorization.CLAccuracyAuthorizationFullAccuracy
import platform.Foundation.NSError
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.timeIntervalSinceNow
import platform.darwin.NSObject
import kotlin.coroutines.resume

actual fun platformLocationTracker(): LocationTracker = IosLocationTracker

// Permission and capture share one foreground manager on the main run
// loop. The manager retains its delegate weakly, so keep it here.
@OptIn(ExperimentalForeignApi::class)
object IosLocationTracker : LocationTracker {
    private var pending = false
    private var waiting: CancellableContinuation<Unit>? = null
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            if (manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) return
            val response = waiting
            waiting = null
            if (response?.isActive == true) response.resume(Unit)
        }

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            pending = false
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            pending = false
        }
    }

    private val manager by lazy {
        CLLocationManager().also {
            it.desiredAccuracy = kCLLocationAccuracyBest
            it.delegate = delegate
        }
    }

    fun isGranted(): Boolean =
        manager.authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
            manager.authorizationStatus == kCLAuthorizationStatusAuthorizedAlways

    fun undecided() = manager.authorizationStatus == kCLAuthorizationStatusNotDetermined

    suspend fun request() = withContext(Dispatchers.Main.immediate) {
        if (!undecided()) return@withContext
        suspendCancellableCoroutine { continuation ->
            waiting?.cancel()
            waiting = continuation
            manager.requestWhenInUseAuthorization()
        }
    }

    fun warmUp() {
        if (isGranted() && !pending) {
            pending = true
            manager.requestLocation()
        }
    }

    override suspend fun lastClaim(): LocationClaim {
        // Disabled system services and a per-app refusal can both report
        // denied. Never check the global setting on the UI thread.
        val claim = withContext(Dispatchers.Main.immediate) { cachedClaim() }
        if (claim.status != LocationStatus.DENIED) return claim
        return withContext(Dispatchers.Default) {
            if (CLLocationManager.locationServicesEnabled()) claim else absent(LocationStatus.DISABLED)
        }
    }

    private fun absent(status: LocationStatus) = LocationClaim(null, null, null, null, null, null, status)

    private fun cachedClaim(): LocationClaim {
        if (!isGranted()) return absent(LocationStatus.DENIED)
        val fix = manager.location ?: return absent(LocationStatus.UNAVAILABLE)
        val accuracy = fix.horizontalAccuracy.toFloat()
        val latitude = fix.coordinate.useContents { latitude }
        val longitude = fix.coordinate.useContents { longitude }
        if (!accuracy.isFinite() || accuracy < 0 || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return absent(LocationStatus.UNAVAILABLE)
        }
        val fullPermission = manager.accuracyAuthorization == CLAccuracyAuthorizationFullAccuracy
        val elapsedMs = -fix.timestamp.timeIntervalSinceNow() * 1000
        return LocationClaim(
            latitude = latitude,
            longitude = longitude,
            accuracyM = accuracy,
            fixAgeMs = fixAgeMillis(elapsedMs),
            provider = "core-location",
            accuracyLevel = if (fullPermission) "full" else "reduced",
            status = fixStatus(fullPermission, accuracy),
            isMocked = fix.sourceInformation?.isSimulatedBySoftware == true,
            mockSignal = fix.sourceInformation?.let { if (it.isSimulatedBySoftware) "MOCKED" else "NOT_INDICATED" },
            fixTimeDevice = if (elapsedMs.isFinite()) NSISO8601DateFormatter().stringFromDate(fix.timestamp) else null,
        ).validate()
    }
}
