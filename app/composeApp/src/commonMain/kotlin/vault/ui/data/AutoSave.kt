package vault.ui.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TYPING_PAUSE_MS = 400L

// Stores a form while it is being typed: one write per pause at most and
// always of the newest value. It belongs to the process scope, so leaving
// the screen never interrupts a write, and a value that could not be
// written stays here to be tried again.
@Stable
internal class AutoSave<T : Any>(
    private val scope: CoroutineScope,
    private val pauseMs: Long = TYPING_PAUSE_MS,
    private val write: suspend (T) -> Unit,
) {
    private val unsaved = MutableStateFlow<T?>(null)
    private val writing = Mutex()
    private var timer: Job? = null

    var failed by mutableStateOf(false)
        private set

    fun changed(value: T) {
        unsaved.value = value
        if (timer?.isActive == true) return
        timer = scope.launch {
            delay(pauseMs)
            flushLater()
        }
    }

    // True when everything typed so far is stored. Cancelling the caller
    // only stops the waiting.
    suspend fun flush(): Boolean {
        flushLater().join()
        return unsaved.value == null
    }

    fun flushLater(): Job = scope.launch { store() }

    // For other work on the same record: no write runs beside it.
    suspend fun <R> exclusive(work: suspend () -> R): R = writing.withLock { work() }

    fun discard() {
        timer?.cancel()
        unsaved.value = null
        failed = false
    }

    private suspend fun store() = writing.withLock {
        while (true) {
            val value = unsaved.value ?: break
            try {
                write(value)
                failed = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
                break
            }
            // A newer value typed meanwhile is written in the next turn.
            unsaved.compareAndSet(value, null)
        }
    }
}
