package vault.ui.capture

import vault.local.IosLocationTracker

// The shared explanation before the first photo is the only place that
// may ask the OS for location permission. A refusal still opens the camera.
class IosLocationAccess : LocationAccess {
    override fun isGranted() = IosLocationTracker.isGranted()
    override suspend fun request() = IosLocationTracker.request()
    override fun warmUp() = IosLocationTracker.warmUp()
}
