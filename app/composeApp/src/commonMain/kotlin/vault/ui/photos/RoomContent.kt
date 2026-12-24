package vault.ui.photos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.CaptureTarget
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.capture.CaptureRequest
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.ScreenHeading
import vault.ui.components.ScreenSpacing
import vault.ui.components.rememberActionRunner

private const val FIRST_SHOT_ITEM = 1

@Composable
internal fun RoomContent(container: AppContainer, data: RoomData, loadError: String?, reload: () -> Unit) {
    val inspectionId = data.snapshot.inspection.id
    val room = data.room
    val state = rememberRoomScreenState()
    val list = rememberLazyListState()
    val taker = rememberPhotoTaker(container)
    val action = rememberActionRunner()
    val capture by container.capture.state.collectAsState()
    val result = capture.forRoom(inspectionId, room.id)

    LaunchedEffect(result) {
        state.onCapture(result)
        if (result is RoomCapture.Saved) container.capture.acknowledge()
    }
    // The answer to a photo appears beside it, wherever the list was.
    val reveal = data.photos.find(state.reveal)
    LaunchedEffect(reveal?.id) {
        if (reveal == null) return@LaunchedEffect
        val shot = ShotCategory.parse(reveal.shotCategory)
        try {
            list.animateScrollToItem(FIRST_SHOT_ITEM + (shot?.ordinal ?: ShotCategory.entries.size))
        } finally {
            // Also when a finger stops the movement.
            state.reveal = null
        }
    }

    fun change(work: suspend LocalSession.() -> Unit) = action.run {
        withContext(Dispatchers.Default) { container.session.work() }
        reload()
    }
    fun photograph(shot: ShotCategory?) = taker.take(
        CaptureRequest(CaptureTarget.INSPECTION, inspectionId, room.id, shot, problem = shot == null),
    )
    val actions = RoomActions(
        photograph = ::photograph,
        setApplicable = { shot, applicable -> change { setApplicable(room, shot, applicable) } },
        answerChange = { shot, tag -> change { answerChange(data, shot, tag) } },
        undoPhoto = { photo -> change { removePhoto(photo) } },
        openPhoto = { state.viewing = it },
        openEntryPhoto = { state.viewingEntry = it.name },
        registerProblem = { state.openProblem(it, null) },
        editProblem = { state.openProblem(it.evidenceId, it.findingId) },
    )

    ListScreen(
        state = list,
        footer = {
            CaptureFailureNotice(container) { it.isFor(inspectionId, room.id) }
            ErrorNotice(action.error)
            RoomFooter(
                data, waiting = taker.busy, enabled = !action.busy, onPhotograph = ::photograph,
                onOpenRoom = { container.navigator.navigate(Route.Room(inspectionId, it.id, it.label)) },
                onReview = { container.navigator.navigate(Route.Review(inspectionId)) },
            )
        },
    ) {
        item(key = "heading") {
            Column(verticalArrangement = ScreenSpacing) {
                ScreenHeading(room.label, roomProgressText(data.progress))
                ErrorNotice(loadError, onRetry = reload)
            }
        }
        items(ShotCategory.entries, key = { it.name }) { shot ->
            ShotCard(container.session, data, shot, state.savedId, enabled = !taker.busy && !action.busy, actions)
        }
        item(key = "problems") { RoomProblems(container.session, data, state.savedId, enabled = !action.busy, actions) }
    }
    RoomOverlays(container, data, state, reload)
}
