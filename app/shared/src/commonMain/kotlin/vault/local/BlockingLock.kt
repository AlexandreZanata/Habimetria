package vault.local

// Reentrant lock for short file work reached from non-suspending code,
// where a coroutine Mutex cannot be used.
internal interface BlockingLock {
    fun <T> hold(block: () -> T): T
}

internal expect fun blockingLock(): BlockingLock
