package vault.local

import platform.Foundation.NSRecursiveLock

internal actual fun blockingLock(): BlockingLock = IosBlockingLock()

private class IosBlockingLock : BlockingLock {
    private val lock = NSRecursiveLock()

    override fun <T> hold(block: () -> T): T {
        lock.lock()
        return try { block() } finally { lock.unlock() }
    }
}
