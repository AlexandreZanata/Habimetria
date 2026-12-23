package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.JourneySnapshot
import vault.local.LocalValidationException
import vault.local.STATUS_SEALED
import vault.local.db.LocalRoom
import vault.nav.Route
import vault.nav.roomsColumns
import vault.nav.windowClassFor
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.PrimaryButton
import vault.ui.components.QuietButton
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.SecondaryButton
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.start.InspectionEdits
import vault.ui.start.RoomStrings

// Step 2: every Room with what it still needs. The pinned button always
// names the next place to go.
@Composable
fun RoomsScreen(container: AppContainer, inspectionId: String) {
    val filed by container.capture.filed.collectAsState()
    val data = rememberLoader(inspectionId, refresh = filed to InspectionEdits.revision) {
        container.session.journey.snapshot(inspectionId) ?: throw LocalValidationException("inspection not found")
    }
    val value = data.value
    val sealed = value?.inspection?.status == STATUS_SEALED
    LaunchedEffect(sealed) { if (sealed) container.navigator.navigate(Route.Concluded(inspectionId)) }
    when {
        value == null -> RoomsLoading(data)
        !sealed -> RoomsContent(container, value, data.error, data::reload)
    }
}

@Composable
private fun RoomsContent(container: AppContainer, snapshot: JourneySnapshot, loadError: String?, reload: () -> Unit) {
    val id = snapshot.inspection.id
    var adding by rememberSaveable { mutableStateOf(false) }
    // IDs kept outside the cards, which regroup when the phone turns.
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val moving = rememberActionRunner()
    val open = { room: LocalRoom -> container.navigator.navigate(Route.Room(id, room.id, room.label)) }
    val move = { room: LocalRoom, to: Int ->
        moving.run {
            withContext(Dispatchers.Default) { container.session.repository.moveRoom(room.id, to) }
            reload()
        }
    }
    BoxWithConstraints {
        val columns = roomsColumns(windowClassFor(maxWidth.value.toInt()))
        ListScreen(
            state = rememberLazyListState(),
            footer = {
                CaptureFailureNotice(container) { it.isFor(id) }
                ErrorNotice(moving.error)
                HubFooter(snapshot, onAdd = { adding = true }, onOpen = open) { container.navigator.navigate(Route.Review(id)) }
            },
        ) {
            item(key = "heading") { ScreenHeading(PhotosStrings.title, hubBody(snapshot)) }
            if (loadError != null) item(key = "error") { ErrorNotice(loadError, onRetry = reload) }
            items(snapshot.rooms.withIndex().chunked(columns), key = { it.first().value.room.id }) { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    line.forEach { (index, progress) ->
                        val room = progress.room
                        RoomCard(container.session, progress, Modifier.weight(1f), onOpen = { open(room) }) {
                            RoomMenu(
                                room.label,
                                onRename = { renaming = room.id },
                                onUp = if (index > 0) ({ move(room, index - 1) }) else null,
                                onDown = if (index < snapshot.rooms.lastIndex) ({ move(room, index + 1) }) else null,
                                onRemove = { removing = room.id },
                            )
                        }
                    }
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (snapshot.rooms.isNotEmpty()) {
                item(key = "add") { SecondaryButton(RoomStrings.addTitle, { adding = true }, icon = Icons.Outlined.Add) }
            }
            item(key = "data") {
                RowsCard {
                    ActionRow(
                        PhotosStrings.reportData, { container.navigator.navigate(Route.ReportData(id)) },
                        icon = Icons.Outlined.Description, supporting = PhotosStrings.reportDataHelp,
                    )
                }
            }
        }
    }
    if (adding) AddRoomSheet(container, id, snapshot.rooms, onDone = reload, onDismiss = { adding = false })
    snapshot.rooms.find { it.room.id == renaming }?.let {
        RenameRoomSheet(container, it.room, snapshot.rooms, onDone = { reload() }, onDismiss = { renaming = null })
    }
    snapshot.rooms.find { it.room.id == removing }?.let {
        RemoveRoomDialog(container, it, onOpenRoom = { open(it.room) }, onRemoved = reload, onDismiss = { removing = null })
    }
}

@Composable
private fun HubFooter(snapshot: JourneySnapshot, onAdd: () -> Unit, onOpen: (LocalRoom) -> Unit, onReview: () -> Unit) {
    val next = hubAction(snapshot)
    FooterActions(
        primary = { modifier ->
            when (next) {
                is NextAction.OpenRoom -> PrimaryButton(
                    if (next.started) PhotosStrings.continueIn(next.room.label) else PhotosStrings.photographRoom(next.room.label),
                    { onOpen(next.room) }, modifier, Icons.Outlined.PhotoCamera,
                )
                NextAction.AddRoom -> PrimaryButton(RoomStrings.addTitle, onAdd, modifier, Icons.Outlined.Add)
                else -> PrimaryButton(PhotosStrings.reviewAction, onReview, modifier)
            }
        },
        secondary = if (!canReviewWithGaps(snapshot)) null else {
            { modifier -> QuietButton(PhotosStrings.reviewWithGaps, onReview, modifier.fillMaxWidth()) }
        },
    )
}

private fun hubBody(snapshot: JourneySnapshot): String = when (hubAction(snapshot)) {
    NextAction.AddRoom -> PhotosStrings.hubEmpty
    NextAction.Review -> PhotosStrings.hubReady
    else -> PhotosStrings.hubHelp
}
