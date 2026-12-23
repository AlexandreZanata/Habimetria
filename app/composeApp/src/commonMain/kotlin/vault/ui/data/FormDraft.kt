package vault.ui.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// One typed value of a record: how it is typed, read and replaced.
internal interface FormInput<D> {
    val style: InputStyle
    val read: (D) -> String
    val write: (D, String) -> D
}

// The record behind a form while it is edited. `value` is always something
// the record accepts. Text it refuses, such as half a CPF, stays in
// `pending`: visible on screen, never stored and never in the way of the
// other fields.
@Stable
internal open class FormDraft<D : Any, I : FormInput<D>>(
    stored: D,
    private val inputs: List<I>,
    private val accepts: (D) -> Boolean,
    private val onChange: (D) -> Unit,
) {
    var value by mutableStateOf(stored)
        private set
    var pending by mutableStateOf(emptyMap<I, String>())
        private set

    fun text(input: I): String = pending[input] ?: input.read(value)

    fun type(input: I, text: String) {
        val next = input.write(value, text)
        if (accepts(next)) {
            pending = pending - input
            store(next)
            retryPending()
        } else {
            pending = pending + (input to text)
        }
    }

    // Changes that are not typing. False when the record refuses it.
    fun change(update: (D) -> D): Boolean {
        val next = update(value)
        if (!accepts(next)) return false
        store(next)
        retryPending()
        return true
    }

    fun discardPending(fields: Collection<I> = pending.keys) {
        pending = pending - fields.toSet()
    }

    // `pending` as plain text, for the saved state of the screen.
    fun pendingAsText(): List<String> = pending.flatMap { (input, text) -> listOf(input.toString(), text) }

    fun restorePending(saved: List<String>) {
        if (pending.isNotEmpty()) return
        saved.chunked(2).forEach { (name, text) ->
            inputs.firstOrNull { it.toString() == name }?.let { type(it, text) }
        }
    }

    protected open fun settled(before: D, after: D): D = after

    protected fun store(next: D) {
        if (next == value) return
        value = settled(value, next)
        onChange(value)
    }

    // A text refused only because the whole record was too long may fit now.
    private fun retryPending() {
        for ((input, text) in pending) {
            val next = input.write(value, text)
            if (!accepts(next)) continue
            pending = pending - input
            store(next)
        }
    }
}
