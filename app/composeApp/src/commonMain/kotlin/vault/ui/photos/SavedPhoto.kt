package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import vault.local.FindingRow
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.ui.Strings
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// Says that the photo is safe, right where it was taken, and stays until
// the next one: no timeout to beat and nothing over the main button. Once
// a problem is marked, taking the photo back is a deliberate deletion.
@Composable
internal fun SavedPhoto(problems: List<FindingRow>, photo: LocalEvidence, enabled: Boolean, actions: RoomActions) {
    if (problems.isNotEmpty()) {
        Notice(PhotosStrings.problemsSaved(problems.map { it.label }), NoticeKind.SUCCESS)
        return
    }
    val guided = ShotCategory.parse(photo.shotCategory) != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Notice(
            if (guided) PhotosStrings.photoSaved else PhotosStrings.photoSavedWithoutProblem,
            NoticeKind.SUCCESS,
            actionLabel = Strings.undo,
            onAction = { if (enabled) actions.undoPhoto(photo) },
        )
        if (guided) SupportingText(PhotosStrings.sawProblem)
        SecondaryButton(
            PhotosStrings.registerProblem, { actions.registerProblem(photo.id) },
            icon = Icons.Outlined.ReportProblem, enabled = enabled,
        )
    }
}
