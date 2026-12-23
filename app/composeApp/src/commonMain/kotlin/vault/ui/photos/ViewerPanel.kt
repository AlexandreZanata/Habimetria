package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.FindingRow
import vault.local.db.LocalEvidence
import vault.ui.components.ActionRow
import vault.ui.components.ActionRunner
import vault.ui.components.ButtonPair
import vault.ui.components.ErrorNotice
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// What is known about the photo on screen and what can be done with it.
@Composable
internal fun ViewerPanel(
    photo: LocalEvidence,
    problems: List<FindingRow>,
    editable: Boolean,
    state: ViewerState,
    action: ActionRunner,
    modifier: Modifier,
    onTurn: () -> Unit,
) {
    Surface(modifier, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            problems.forEach { ProblemLine(it, onEdit = if (editable) ({ state.editing = it.findingId }) else null) }
            if (problems.isEmpty()) SupportingText(PhotosStrings.noProblemInPhoto, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (editable) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (photo.roomId != null) {
                        SecondaryButton(
                            PhotosStrings.registerProblem, { state.marking = true },
                            icon = Icons.Outlined.ReportProblem, enabled = !action.busy,
                        )
                    }
                    ButtonPair(
                        secondary = {
                            SecondaryButton(
                                PhotosStrings.deletePhoto, { state.deleting = true },
                                icon = Icons.Outlined.DeleteOutline, enabled = !action.busy, destructive = true,
                            )
                        },
                        primary = {
                            SecondaryButton(PhotosStrings.rotate, onTurn, icon = Icons.AutoMirrored.Outlined.RotateRight, enabled = !action.busy)
                        },
                    )
                }
                if (!state.deleting) ErrorNotice(action.error, Modifier.padding(horizontal = 16.dp))
            }
            TechnicalDetails(photo, state.showDetails, onToggle = { state.showDetails = !state.showDetails })
        }
    }
}

@Composable
private fun ProblemLine(problem: FindingRow, onEdit: (() -> Unit)?) = ActionRow(
    problem.label, onEdit,
    icon = Icons.Outlined.ReportProblem,
    supporting = problem.note,
    trailing = if (onEdit == null) null else {
        { Icon(Icons.Outlined.Edit, PhotosStrings.editProblem, tint = MaterialTheme.colorScheme.primary) }
    },
)
