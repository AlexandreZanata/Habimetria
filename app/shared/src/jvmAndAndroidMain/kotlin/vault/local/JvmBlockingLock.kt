package vault.local

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal actual fun blockingLock(): BlockingLock = JvmBlockingLock()

private class JvmBlockingLock : BlockingLock {
    private val lock = ReentrantLock()

    override fun <T> hold(block: () -> T): T = lock.withLock(block)
}
