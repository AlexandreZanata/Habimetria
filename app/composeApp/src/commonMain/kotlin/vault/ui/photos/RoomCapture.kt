package vault.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import vault.local.CaptureTarget
import vault.ui.AppContainer
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState
import vault.ui.components.Notice
import vault.ui.components.NoticeKind

// What the last capture means for one Room. The camera belongs to the
// process, so a result may arrive while another Room is on screen: it
// waits for its own Room and never shows up in the wrong one.
internal sealed interface RoomCapture {
    data object None : RoomCapture

    // Only one photo at a time, so a photo of any Room blocks the buttons.
    data object Busy : RoomCapture
    data class Saved(val photoId: String, val askProblem: Boolean) : RoomCapture
    data object Failed : RoomCapture
}

internal fun CaptureState.forRoom(inspectionId: String, roomId: String): RoomCapture = when (this) {
    CaptureState.Idle -> RoomCapture.None
    is CaptureState.Taking -> RoomCapture.Busy
    is CaptureState.Saved ->
        if (request.isFor(inspectionId, roomId)) RoomCapture.Saved(photoId, request.problem) else RoomCapture.None
    is CaptureState.Failed -> if (request.isFor(inspectionId, roomId)) RoomCapture.Failed else RoomCapture.None
}

internal fun CaptureRequest.isFor(inspectionId: String): Boolean =
    target == CaptureTarget.INSPECTION && ownerId == inspectionId

internal fun CaptureRequest.isFor(inspectionId: String, roomId: String): Boolean =
    isFor(inspectionId) && this.roomId == roomId

// Shown where the photo was asked for and where an unsaved shot belongs.
internal fun CaptureState.Failed.concerns(accepts: (CaptureRequest) -> Boolean): Boolean =
    accepts(request) || unsaved?.let(accepts) == true

// Why the photo asked by this screen was not saved. A shot that is still
// on disk offers saving it again and cannot be dismissed by accident.
@Composable
fun CaptureFailureNotice(container: AppContainer, modifier: Modifier = Modifier, accepts: (CaptureRequest) -> Boolean) {
    val state by container.capture.state.collectAsState()
    val failed = (state as? CaptureState.Failed)?.takeIf { it.concerns(accepts) } ?: return
    Notice(
        failed.message, NoticeKind.ERROR, modifier,
        actionLabel = if (failed.canRetry) PhotosStrings.retrySaving else null,
        onAction = container.capture::retry,
        onDismiss = if (failed.canRetry) null else container.capture::acknowledge,
    )
}
