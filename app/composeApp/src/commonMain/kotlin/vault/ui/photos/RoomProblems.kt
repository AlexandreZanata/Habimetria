package vault.ui.photos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScreenSpacing
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// What was found in the Room, including photos taken for a problem that
// still have none marked. The photo opens the viewer; the text opens the
// problem.
@Composable
internal fun RoomProblems(session: LocalSession, data: RoomData, savedId: String?, enabled: Boolean, actions: RoomActions) {
    val unmarked = data.photos.others.filter { data.problemsOf(it.id).isEmpty() }
    if (data.problems.isEmpty() && unmarked.isEmpty()) return
    Column(verticalArrangement = ScreenSpacing) {
        SectionTitle(PhotosStrings.roomProblems)
        data.photos.others.find { it.id == savedId }?.let { SavedPhoto(data.problemsOf(it.id), it, enabled, actions) }
        RowsCard {
            data.problems.forEachIndexed { index, problem ->
                if (index > 0) RowDivider()
                ProblemRow(session, data, data.photos.find(problem.evidenceId), problem.label, problem.note, actions) {
                    actions.editProblem(problem)
                }
            }
            unmarked.forEachIndexed { index, photo ->
                if (index > 0 || data.problems.isNotEmpty()) RowDivider()
                ProblemRow(session, data, photo, PhotosStrings.photoWithoutProblem, PhotosStrings.tapToRegister, actions) {
                    actions.registerProblem(photo.id)
                }
            }
        }
    }
}

@Composable
private fun ProblemRow(
    session: LocalSession,
    data: RoomData,
    photo: LocalEvidence?,
    title: String,
    supporting: String?,
    actions: RoomActions,
    onClick: () -> Unit,
) {
    Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (photo != null) {
            val shot = PhotosStrings.shotOrOther(ShotCategory.parse(photo.shotCategory), hasProblem = true)
            val at = data.photos.ids.indexOf(photo.id) + 1
            PhotoThumb(
                session, photo, PhotosStrings.photo(data.room.label, shot, at, data.photos.ids.size, emptyList()),
                marked = false, onClick = { actions.openPhoto(photo.id) },
            )
        }
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 80.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (supporting != null) SupportingText(supporting)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
