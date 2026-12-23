package vault.ui.concluded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import vault.local.InspectionCard
import vault.local.KIND_ENTRY
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.inspection.StartExitDialog

internal enum class NextStep { START_EXIT, COMPARE, NEW_PROBLEM }

// Only what makes sense for this Inspection; each step stands alone.
internal fun nextSteps(card: InspectionCard, hasEntry: Boolean): List<NextStep> = listOfNotNull(
    NextStep.START_EXIT.takeIf {
        card.inspection.kind == KIND_ENTRY && card.inspection.tenancyId != null && !card.hasLinkedExit && !card.propertyArchived
    },
    NextStep.COMPARE.takeIf { hasEntry },
    NextStep.NEW_PROBLEM.takeIf { card.propertyId != null },
)

@Composable
internal fun NextSteps(container: AppContainer, data: ConcludedData) {
    val card = data.card
    val id = card.inspection.id
    var startingExit by rememberSaveable { mutableStateOf(false) }
    val steps = nextSteps(card, data.hasEntry)
    if (steps.isEmpty()) return
    SectionTitle(ConcludedStrings.nextSteps)
    RowsCard {
        steps.forEachIndexed { index, step ->
            if (index > 0) RowDivider()
            when (step) {
                NextStep.START_EXIT ->
                    StepRow(Strings.startExit, ConcludedStrings.startExitHelp, Icons.AutoMirrored.Outlined.Logout) { startingExit = true }
                NextStep.COMPARE ->
                    StepRow(ConcludedStrings.compare, ConcludedStrings.compareHelp, Icons.AutoMirrored.Outlined.CompareArrows) {
                        container.navigator.navigate(Route.Compare(id))
                    }
                NextStep.NEW_PROBLEM ->
                    StepRow(ConcludedStrings.newProblem, ConcludedStrings.newProblemHelp, Icons.Outlined.ReportProblem) {
                        card.propertyId?.let { container.navigator.navigate(Route.Occurrences(it, id)) }
                    }
            }
        }
    }
    val tenancyId = card.inspection.tenancyId
    if (startingExit && tenancyId != null) {
        val offset = remember { deviceUtcOffsetMinutes() }
        StartExitDialog(container, tenancyId, formatDeviceDate(card.inspection.sealedAtDevice, offset), onDismiss = { startingExit = false })
    }
}

@Composable
private fun StepRow(title: String, help: String, icon: ImageVector, onClick: () -> Unit) =
    ActionRow(title, onClick, icon = icon, supporting = help)
