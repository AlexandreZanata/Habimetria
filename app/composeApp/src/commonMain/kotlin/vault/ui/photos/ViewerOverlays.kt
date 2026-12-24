package vault.ui.photos

import androidx.compose.runtime.Composable
import vault.local.FindingRow
import vault.local.db.LocalEvidence
import vault.ui.AppContainer
import vault.ui.components.ActionRunner
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice

// Questions about the photo on screen: its problem and its deletion.
@Composable
internal fun ViewerOverlays(
    container: AppContainer,
    photo: LocalEvidence,
    problems: List<FindingRow>,
    state: ViewerState,
    action: ActionRunner,
    onChanged: () -> Unit,
    onDelete: () -> Unit,
) {
    val roomId = photo.roomId
    val finding = problems.firstOrNull { it.findingId == state.editing }
    if (roomId != null && (state.marking || finding != null)) {
        ProblemSheet(container, roomId, photo.id, finding, onDismiss = state::closeProblem, onSaved = onChanged)
    }
    if (!state.deleting) return
    ConfirmDialog(
        title = PhotosStrings.deletePhotoTitle,
        confirmLabel = PhotosStrings.deletePhoto,
        destructive = true,
        busy = action.busy,
        onDismiss = { state.deleting = false },
        onConfirm = onDelete,
    ) {
        BodyText(PhotosStrings.deletePhotoBody)
        ErrorNotice(action.error)
    }
}
