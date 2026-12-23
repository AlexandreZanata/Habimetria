package vault.ui.concluded

import vault.local.FinishState
import vault.local.ReportFailure
import vault.local.db.LocalReport

// What the page says about the PDF of a concluded Inspection.
internal sealed interface ReportStatus {
    // The key store could not be opened, so nothing is known right now.
    data object Unavailable : ReportStatus
    data object NotGenerated : ReportStatus
    data class Generating(val page: Int, val pages: Int) : ReportStatus {
        val progress: Float? get() = if (pages > 0) page / pages.toFloat() else null
    }

    // `newerFailed`: a later version was tried and is not there.
    data class Ready(val report: LocalReport, val newerFailed: ReportFailure? = null) : ReportStatus
    data class Failed(val reason: ReportFailure) : ReportStatus
}

// Combines this process's work with what is stored. A valid PDF is never
// hidden by a later version that failed or was cancelled. `alteredId` is a
// Report that did not pass the check made before every share; `readable` is
// false when the stored ones could not be read.
internal fun reportStatus(
    state: FinishState,
    latest: LocalReport?,
    alteredId: String? = null,
    readable: Boolean = true,
): ReportStatus {
    if (state is FinishState.Running) return ReportStatus.Generating(state.page, state.pages)
    val failure = when (state) {
        is FinishState.Failed -> state.reason
        // Asked for a PDF and the frozen data was not found: say it failed.
        is FinishState.Blocked -> ReportFailure.OTHER.takeIf { latest == null }
        else -> null
    }
    val finished = (state as? FinishState.Ready)?.report
    val report = listOfNotNull(finished, latest).maxByOrNull { it.versionNumber }
    return when {
        report == null && !readable -> ReportStatus.Unavailable
        report == null -> if (failure == null) ReportStatus.NotGenerated else ReportStatus.Failed(failure)
        failure == ReportFailure.REPORT_ALTERED -> ReportStatus.Failed(failure)
        report.id == alteredId ->
            ReportStatus.Failed(failure?.takeIf { it != ReportFailure.CANCELLED } ?: ReportFailure.REPORT_ALTERED)
        // Cancelling was the user's own choice: nothing to explain.
        else -> ReportStatus.Ready(report, failure?.takeIf { it != ReportFailure.CANCELLED })
    }
}

// Changes once per step, not once per page, so the page is read again only
// when something new was stored.
internal fun readAgainKey(state: FinishState): String = when (state) {
    FinishState.Idle -> "idle"
    is FinishState.Running -> "running-${state.stage}"
    is FinishState.Ready -> "ready-${state.report.id}"
    is FinishState.Failed -> "failed-${state.reason}"
    is FinishState.Blocked -> "blocked"
}

// Sealing is under way or has just ended; the stored row may still say DRAFT.
internal fun isConcluding(state: FinishState): Boolean = when (state) {
    is FinishState.Running, is FinishState.Ready -> true
    is FinishState.Failed -> state.concluded
    FinishState.Idle, is FinishState.Blocked -> false
}
