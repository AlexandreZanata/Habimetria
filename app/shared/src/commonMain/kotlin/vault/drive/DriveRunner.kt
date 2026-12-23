package vault.drive

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vault.local.deviceNowIso

internal data class DriveProgress(val ticket: String, val sent: Int, val total: Int)

// Goes through the queue, one Report at a time and one run at a time. A tap
// only changes the stored queue; the run notices and lets go.
internal class DriveRunner(
    private val store: DriveStateStore,
    private val sources: DriveSources,
    private val api: DriveApi,
    private val calls: (accept: suspend (token: String) -> Unit) -> DriveCalls,
) {
    private val turn = Mutex()
    private val sending = MutableStateFlow<DriveProgress?>(null)
    val progress: StateFlow<DriveProgress?> get() = sending

    suspend fun run(): DriveRun = turn.withLock {
        val tried = mutableSetOf<String>()
        while (true) {
            val next = store.state.value.reports.firstOrNull { it.waiting && it.pending?.ticket !in tried } ?: break
            val ticket = requireNotNull(next.pending).ticket
            tried += ticket
            val goOn = try {
                whileWanted(ticket) { deliver(next, ticket) }
            } finally {
                sending.value = null
            }
            if (!goOn) break
        }
        // Through the store, which notices a full erase in the meantime.
        val left = store.update { it }.reports
        when {
            left.any { it.waiting } -> DriveRun.RETRY
            left.any { it.pending != null } -> DriveRun.STOPPED
            else -> DriveRun.DONE
        }
    }

    // A cancel, a removal or a new account interrupts even a request that
    // is on its way.
    private suspend fun whileWanted(ticket: String, work: suspend () -> Boolean): Boolean = coroutineScope {
        val working = async { work() }
        val watching = launch {
            store.state.first { !it.isWaiting(ticket) }
            working.cancel()
        }
        try {
            working.await()
        } catch (_: CancellationException) {
            currentCoroutineContext().ensureActive()
            true
        } finally {
            watching.cancel()
        }
    }

    // False when the network or Google is not available now, so the other
    // Reports would not get further either.
    private suspend fun deliver(report: DriveReport, ticket: String): Boolean = try {
        try {
            send(report, ticket)
            true
        } catch (e: DriveException) {
            val problem = e.fault.problem()
            if (problem != null) store.update { it.stopped(ticket, problem) }
            problem != null
        } catch (e: DriveSourceException) {
            // Deleting a Report also takes its files away.
            if (sources.exists(report)) store.update { it.stopped(ticket, e.problem) } else drop(report, ticket)
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // The phone could not read or write, not even why it stopped. This
        // Report stays in the queue, which is what makes the run end in RETRY.
        true
    }

    private suspend fun send(report: DriveReport, ticket: String) {
        val plan = sources.plan(report, requireNotNull(report.pending).contents) ?: return drop(report, ticket)
        DriveDelivery(report, plan, store, sources, api, calls) { sent, total ->
            sending.value = DriveProgress(ticket, sent, total)
        }.send()
        store.update { it.finished(ticket, deviceNowIso()) }
    }

    private suspend fun drop(report: DriveReport, ticket: String) {
        val kept = sources.inspectionExists(report.inspectionId)
        store.update { if (kept) it.dropped(ticket) else it.forgotten(report.inspectionId) }
    }
}
