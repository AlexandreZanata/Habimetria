package vault.ui.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.LocalSession
import vault.ui.AppContainer
import vault.ui.capture.CaptureState
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.rememberActionRunner
import vault.ui.photos.PhotoViewer
import vault.ui.photos.PhotosStrings
import vault.ui.photos.ProblemSheet
import vault.ui.photos.removePhoto

// Everything that opens over Review. `onChanged` reads the screen again.
@Composable
internal fun ReviewOverlays(
    container: AppContainer,
    data: ReviewData,
    state: ReviewUiState,
    canFinish: Boolean,
    enabled: Boolean,
    onChanged: () -> Unit,
) {
    val id = data.snapshot.inspection.id
    state.viewingPhoto?.let { photoId ->
        PhotoViewer(
            container, id, data.problems.map { it.evidenceId }.distinct(), photoId, editable = enabled,
            onClose = { state.viewingPhoto = null }, onChanged = onChanged,
        )
    }
    data.problems.find { it.findingId == state.editingProblem }?.let { row ->
        ProblemSheet(
            container, row.roomId, row.evidenceId, row,
            onDismiss = { state.editingProblem = null }, onSaved = onChanged,
        )
    }
    data.problems.find { it.findingId == state.removingProblem }?.let { row ->
        RemovalDialog(
            container, PhotosStrings.removeProblemTitle, "${row.label}, ${row.roomLabel}. ${PhotosStrings.removeProblemBody}",
            PhotosStrings.removeProblem, onDismiss = { state.removingProblem = null }, onChanged,
        ) { repository.deleteFinding(row.findingId) }
    }
    data.photos.find { it.id == state.deletingPhoto }?.let { photo ->
        RemovalDialog(
            container, PhotosStrings.deletePhotoTitle,
            "${ReviewStrings.photoOf(data.roomOf(photo), photo.sequence)}. ${PhotosStrings.deletePhotoBody}",
            PhotosStrings.deletePhoto, onDismiss = { state.deletingPhoto = null }, onChanged,
        ) { removePhoto(photo) }
    }
    // A question that no longer applies must not come back by itself.
    LaunchedEffect(canFinish) { if (!canFinish) state.confirming = false }
    if (state.confirming && canFinish) {
        FinishDialog(data, onDismiss = { state.confirming = false }, onConfirm = {
            state.confirming = false
            // Asked again at the last moment: a photo may have started since.
            if (container.capture.state.value !is CaptureState.Taking) container.finishing.finish(id)
        })
    }
}

@Composable
private fun RemovalDialog(
    container: AppContainer,
    title: String,
    body: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
    remove: suspend LocalSession.() -> Unit,
) {
    val action = rememberActionRunner()
    ConfirmDialog(
        title = title,
        confirmLabel = confirmLabel,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                withContext(Dispatchers.Default) { container.session.remove() }
                onChanged()
                onDismiss()
            }
        },
    ) {
        BodyText(body)
        ErrorNotice(action.error)
    }
}
