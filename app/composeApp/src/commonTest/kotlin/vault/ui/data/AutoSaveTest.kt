package vault.ui.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoSaveTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined + Job())
    private val written = mutableListOf<String>()

    // Long enough that only an explicit flush writes in these tests.
    private fun saver(write: suspend (String) -> Unit = { written += it }) = AutoSave(scope, pauseMs = 60_000, write = write)

    private fun <T> AutoSave<T>.flushed(): Boolean? where T : Any {
        var result: Boolean? = null
        scope.launch { result = flush() }
        return result
    }

    @Test
    fun flushingWritesTheLastCharacterOnce() {
        val save = saver()
        "Ana".indices.forEach { save.changed("Ana".take(it + 1)) }
        assertEquals(emptyList(), written)
        assertEquals(true, save.flushed())
        assertEquals(true, save.flushed())
        assertEquals(listOf("Ana"), written)
    }

    @Test
    fun pauseInTypingWritesByItself() {
        val save = AutoSave<String>(scope, pauseMs = 0) { written += it }
        save.changed("A")
        assertEquals(listOf("A"), written)
    }

    @Test
    fun valueTypedDuringAWriteIsWrittenNext() {
        val gate = CompletableDeferred<Unit>()
        val save = saver { if (it == "A") gate.await(); written += it }
        save.changed("A")
        save.flushLater()
        save.changed("An")
        save.changed("Ana")
        gate.complete(Unit)
        assertEquals(listOf("A", "Ana"), written)
        assertEquals(true, save.flushed())
    }

    @Test
    fun failedWriteKeepsTheValueForTheNextTry() {
        var full = true
        val save = saver { if (full) throw IllegalStateException("disk full"); written += it }
        save.changed("Ana")
        assertEquals(false, save.flushed())
        assertTrue(save.failed)
        full = false
        assertEquals(true, save.flushed())
        assertFalse(save.failed)
        assertEquals(listOf("Ana"), written)
    }

    @Test
    fun discardedValueIsNeverWritten() {
        val save = saver()
        save.changed("Ana")
        save.discard()
        assertEquals(true, save.flushed())
        assertEquals(emptyList(), written)
    }
}
