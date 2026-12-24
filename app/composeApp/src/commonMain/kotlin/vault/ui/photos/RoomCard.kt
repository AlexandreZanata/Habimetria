package vault.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.RoomProgress
import vault.ui.brand.brand
import vault.ui.components.PanelCard
import vault.ui.components.StoredPhoto
import vault.ui.components.SupportingText

// One Room in the list: its picture, name and what is missing, in words.
// The whole card opens it; `menu` changes its order and name.
@Composable
internal fun RoomCard(
    session: LocalSession,
    progress: RoomProgress,
    modifier: Modifier,
    onOpen: () -> Unit,
    menu: @Composable () -> Unit,
) {
    PanelCard(modifier, onClick = onOpen) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            RoomPicture(session, progress)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(progress.room.label, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (progress.missing.isEmpty()) {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = MaterialTheme.brand.success)
                    }
                    SupportingText(roomProgressText(progress))
                }
            }
            menu()
        }
    }
}

@Composable
private fun RoomPicture(session: LocalSession, progress: RoomProgress) {
    val frame = Modifier.size(64.dp).clip(MaterialTheme.shapes.medium)
    val preview = progress.preview
    if (preview != null) {
        // The card already says the name and the state.
        StoredPhoto(session, preview.id, null, frame, rotation = preview.displayRotation)
    } else {
        Box(frame.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.PhotoCamera, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// `onUp` and `onDown` are null at the ends of the list.
@Composable
internal fun RoomMenu(
    label: String,
    onRename: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    onRemove: () -> Unit,
    enabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    val choose = { action: () -> Unit -> open = false; action() }
    Box {
        IconButton({ open = true }, enabled = enabled) { Icon(Icons.Filled.MoreVert, PhotosStrings.roomOptions(label)) }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem({ Text(PhotosStrings.renameRoom) }, { choose(onRename) })
            if (onUp != null) DropdownMenuItem({ Text(PhotosStrings.moveUp) }, { choose(onUp) })
            if (onDown != null) DropdownMenuItem({ Text(PhotosStrings.moveDown) }, { choose(onDown) })
            DropdownMenuItem(
                { Text(PhotosStrings.removeRoom, color = MaterialTheme.colorScheme.error) }, { choose(onRemove) },
            )
        }
    }
}
