package vault.ui.capture

import vault.local.IosLocationTracker

// The first photo offers permission. Privacy allows an explicit request
// later if "Agora não" deferred the OS prompt.
class IosLocationAccess : LocationAccess {
    override fun isGranted() = IosLocationTracker.isGranted()
    override fun canRequestAfterDeferral() = IosLocationTracker.undecided()
    override suspend fun request() = IosLocationTracker.request()
    override fun warmUp() = IosLocationTracker.warmUp()
}
