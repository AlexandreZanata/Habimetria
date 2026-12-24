package vault.ui.concluded

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import vault.ui.AppContainer
import vault.ui.components.ActionRunner
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.InspectionStrings
import vault.ui.inspection.ReportHandOff

// Shares or opens one PDF. An altered file is a state of the Report, not a
// passing message, so it is reported to `onAltered` with its ID.
@Stable
internal class ReportSharing(
    private val inspectionId: String,
    private val handOff: ReportHandOff,
    private val runner: ActionRunner,
    private val onAltered: (String) -> Unit,
) {
    private var message by mutableStateOf<String?>(null)
    var sharing by mutableStateOf(false)
        private set
    val busy: Boolean get() = runner.busy
    val problem: String? get() = message ?: runner.error

    fun share(reportId: String) {
        if (busy) return
        sharing = true
        run(reportId) { handOff.share(inspectionId, reportId) }
    }

    fun open(reportId: String) = run(reportId) { handOff.open(inspectionId, reportId) }

    private fun run(reportId: String, work: suspend () -> String?) = runner.run {
        message = null
        try {
            val answer = work()
            if (answer == InspectionStrings.alteredReport) onAltered(reportId) else message = answer
        } finally {
            sharing = false
        }
    }
}

@Composable
internal fun rememberReportSharing(container: AppContainer, inspectionId: String, onAltered: (String) -> Unit): ReportSharing {
    val runner = rememberActionRunner()
    val altered by rememberUpdatedState(onAltered)
    return remember(inspectionId) {
        ReportSharing(inspectionId, ReportHandOff(container.session, container.documents), runner) { altered(it) }
    }
}
