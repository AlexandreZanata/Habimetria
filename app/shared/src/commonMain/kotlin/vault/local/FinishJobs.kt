package vault.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import vault.local.db.LocalReport

// What this process is doing for one Inspection. It starts Idle after every
// restart; ReportGenerator.latestReady tells what already exists.
sealed interface FinishState {
    data object Idle : FinishState
    data class Running(val stage: FinishStage, val page: Int = 0, val pages: Int = 0) : FinishState
    data class Ready(val report: LocalReport) : FinishState

    // `concluded` separates a missing PDF from an Inspection still in DRAFT.
    data class Failed(val reason: ReportFailure, val concluded: Boolean) : FinishState
    data class Blocked(val reasons: List<String>, val eligibility: SealEligibility? = null) : FinishState
}

// Runs finishing outside any screen, so leaving one never cancels a PDF.
// `scope` must outlive the screens and use a background dispatcher. One job
// per Inspection, and only a new call starts another attempt.
class FinishJobs(
    private val scope: CoroutineScope,
    private val finisher: InspectionFinisher,
    private val renderer: PlanRenderer,
) {
    private class Slot {
        val state = MutableStateFlow<FinishState>(FinishState.Idle)
        val job = MutableStateFlow<Job?>(null)
    }

    private val slots = MutableStateFlow<Map<String, Slot>>(emptyMap())

    fun state(inspectionId: String): StateFlow<FinishState> = slot(inspectionId).state.asStateFlow()

    fun finish(inspectionId: String) = start(inspectionId, FinishStage.CHECKING) { onStage, onProgress ->
        finisher.finish(inspectionId, renderer, onStage, onProgress)
    }

    fun generate(inspectionId: String, newVersion: Boolean = false) = start(inspectionId, FinishStage.RENDERING) { onStage, onProgress ->
        finisher.generate(inspectionId, renderer, newVersion, onStage, onProgress)
    }

    // A seal already being written completes; only what comes after it stops.
    fun cancel(inspectionId: String) {
        slot(inspectionId).job.value?.cancel()
    }

    // Drops a finished result that no longer describes the Inspection, for
    // example after its Report was deleted. A running job is left alone.
    fun forget(inspectionId: String) {
        val state = slot(inspectionId).state
        val current = state.value
        if (current !is FinishState.Running) state.compareAndSet(current, FinishState.Idle)
    }

    private fun slot(inspectionId: String): Slot =
        slots.updateAndGet { if (inspectionId in it) it else it + (inspectionId to Slot()) }.getValue(inspectionId)

    private fun start(
        inspectionId: String,
        first: FinishStage,
        work: suspend (onStage: (FinishStage) -> Unit, onProgress: (Int, Int) -> Unit) -> FinishOutcome,
    ) {
        val slot = slot(inspectionId)
        if (!slot.claim(first)) return
        var concluded = first == FinishStage.RENDERING
        var result: FinishState? = null
        val job = scope.launch {
            result = try {
                work(
                    { stage ->
                        if (stage == FinishStage.RENDERING) concluded = true
                        slot.state.value = FinishState.Running(stage)
                    },
                    { page, pages -> slot.state.value = FinishState.Running(FinishStage.RENDERING, page, pages) },
                ).toState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                FinishState.Failed(reportFailureOf(e), concluded)
            }
        }
        slot.job.value = job
        // Published on completion, not inside the job: a scope that is
        // already closed never runs the block and must still end the state.
        job.invokeOnCompletion {
            slot.state.value = result ?: FinishState.Failed(ReportFailure.CANCELLED, concluded)
        }
    }

    // Moves to Running in one step, so two taps can never start two jobs.
    private fun Slot.claim(first: FinishStage): Boolean {
        while (true) {
            val current = state.value
            if (current is FinishState.Running) return false
            if (state.compareAndSet(current, FinishState.Running(first))) return true
        }
    }

    private fun FinishOutcome.toState(): FinishState = when (this) {
        is FinishOutcome.Completed -> FinishState.Ready(report)
        is FinishOutcome.SealedWithoutPdf -> FinishState.Failed(reportFailureOf(cause), concluded = true)
        is FinishOutcome.Blocked -> FinishState.Blocked(reasons, eligibility)
    }
}
