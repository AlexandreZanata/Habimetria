package vault.ui.photos

import androidx.compose.runtime.Composable
import vault.local.ShotCategory
import vault.ui.AppContainer

// What opens above the Room: the viewer, the entry photo and the problem
// sheet, which waits for its rows so it never opens empty.
@Composable
internal fun RoomOverlays(container: AppContainer, data: RoomData, state: RoomScreenState, reload: () -> Unit) {
    val inspectionId = data.snapshot.inspection.id
    // Not tied to the first photo: it may be deleted while others remain.
    state.viewing?.let { startId ->
        PhotoViewer(
            container, inspectionId, data.photos.ids, startId, editable = true,
            onClose = { state.viewing = null }, onChanged = reload,
        )
    }
    ShotCategory.parse(state.viewingEntry)?.let(data.entryPhotos::get)?.let { photo ->
        PhotoViewer(
            container, photo.inspectionId, listOf(photo.id), photo.id, editable = false,
            onClose = { state.viewingEntry = null }, onChanged = {},
        )
    }
    val photo = data.photos.find(state.problemPhoto)
    val finding = data.problems.firstOrNull { it.findingId == state.problemId }
    if (photo != null && (state.problemId == null || finding != null)) {
        ProblemSheet(container, data.room.id, photo.id, finding, onDismiss = state::closeProblem, onSaved = reload)
    }
}
