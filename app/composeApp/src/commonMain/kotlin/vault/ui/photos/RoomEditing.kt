package vault.ui.photos

import androidx.compose.runtime.Composable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.RoomProgress
import vault.local.db.LocalRoom
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger
import vault.ui.start.RoomNameSheet
import vault.ui.start.RoomStrings

// Adding, renaming and removing Rooms while the Inspection is a DRAFT.
@Composable
internal fun AddRoomSheet(
    container: AppContainer,
    inspectionId: String,
    rooms: List<RoomProgress>,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) = RoomNameSheet(
    title = RoomStrings.addTitle,
    initial = "",
    confirmLabel = Strings.add,
    existing = rooms.map { it.room.label },
    onConfirm = { name ->
        withContext(Dispatchers.Default) { container.session.repository.addRoom(inspectionId, name) }
        onDone()
    },
    onDismiss = onDismiss,
)

@Composable
internal fun RenameRoomSheet(
    container: AppContainer,
    room: LocalRoom,
    rooms: List<RoomProgress>,
    onDone: (name: String) -> Unit,
    onDismiss: () -> Unit,
) = RoomNameSheet(
    title = RoomStrings.renameTitle,
    initial = room.label,
    confirmLabel = Strings.save,
    existing = rooms.map { it.room.label },
    onConfirm = { name ->
        withContext(Dispatchers.Default) { container.session.repository.renameRoom(room.id, name) }
        onDone(name)
    },
    onDismiss = onDismiss,
)

// A Room with photos is never removed with them: the dialog says how many
// there are and leads to them instead.
@Composable
internal fun RemoveRoomDialog(
    container: AppContainer,
    progress: RoomProgress,
    onOpenRoom: () -> Unit,
    onRemoved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val room = progress.room
    if (progress.photoCount > 0) {
        ConfirmDialog(
            title = PhotosStrings.removeBlockedTitle(room.label, progress.photoCount),
            confirmLabel = PhotosStrings.openRoom(room.label),
            onConfirm = { onDismiss(); onOpenRoom() },
            onDismiss = onDismiss,
        ) { BodyText(PhotosStrings.removeBlocked) }
        return
    }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = PhotosStrings.removeRoomTitle(room.label),
        confirmLabel = PhotosStrings.removeRoom,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                withContext(Dispatchers.Default) { container.session.repository.deleteRoom(room.id) }
                onDismiss()
                onRemoved()
                messenger.show(PhotosStrings.roomRemoved)
            }
        },
    ) {
        BodyText(if (room.sourceRoomId == null) PhotosStrings.removeEmptyRoom else PhotosStrings.removeCopiedRoom)
        ErrorNotice(action.error)
    }
}
