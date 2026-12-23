package vault.ui.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vault.drive.DriveConnection

// `answer` is null while Google's screen is open.
internal data class DriveRequest(val asker: String, val answer: DriveConnection? = null)

// Google's screen covers ours, and rotating it recreates the screen below.
// The request belongs to the process, and each screen finds its own by the
// `asker` in its saved state. Used from the main thread.
internal object DriveRequests {
    private val last = MutableStateFlow<DriveRequest?>(null)
    val state: StateFlow<DriveRequest?> = last.asStateFlow()
    private var job: Job? = null

    // `scope` outlives the screens. A second tap does not ask twice.
    fun start(scope: CoroutineScope, asker: String, connect: suspend () -> DriveConnection) {
        val asking = DriveRequest(asker)
        if (last.value == asking) return
        job?.cancel()
        last.value = asking
        job = scope.launch {
            val answer = try {
                connect()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                DriveConnection.UNREACHABLE
            }
            last.update { if (it == asking) DriveRequest(asker, answer) else it }
        }
    }

    // The user gave up, or the answer was already used.
    fun drop(asker: String) {
        if (last.value?.asker != asker) return
        job?.cancel()
        last.value = null
    }
}
