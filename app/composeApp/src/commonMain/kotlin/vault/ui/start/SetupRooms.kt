package vault.ui.start

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.RoomProgress
import vault.ui.Strings
import vault.ui.components.ActionRunner
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.inspection.InspectionStrings
import vault.ui.photos.RoomMenu

// Rooms of a DRAFT in report order, each with its own menu. A menu keeps
// the name readable on narrow screens and large text.
@Composable
internal fun SetupRooms(
    rooms: List<RoomProgress>,
    action: ActionRunner,
    onAdd: () -> Unit,
    onRename: (RoomProgress) -> Unit,
    onMove: (RoomProgress, Int) -> Unit,
    onRemove: (RoomProgress) -> Unit,
) {
    SectionTitle(
        if (rooms.isEmpty()) SetupStrings.roomsSection else Strings.rooms(rooms.size),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    SupportingText(if (rooms.isEmpty()) SetupStrings.noRooms else SetupStrings.roomsOrder)
    if (rooms.isNotEmpty()) {
        RowsCard {
            rooms.forEachIndexed { index, row ->
                if (index > 0) RowDivider()
                SetupRoomRow(row) {
                    RoomMenu(
                        row.room.label,
                        onRename = { onRename(row) },
                        onUp = if (index > 0) ({ onMove(row, index - 1) }) else null,
                        onDown = if (index < rooms.lastIndex) ({ onMove(row, index + 1) }) else null,
                        onRemove = { onRemove(row) },
                        enabled = !action.busy,
                    )
                }
            }
        }
    }
    ErrorNotice(action.error)
    SecondaryButton(RoomStrings.addTitle, onAdd, icon = Icons.Filled.Add, enabled = !action.busy)
}

@Composable
private fun SetupRoomRow(row: RoomProgress, menu: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(row.room.label, style = MaterialTheme.typography.titleSmall)
        SupportingText(if (row.photoCount == 0) InspectionStrings.noPhotos else Strings.photos(row.photoCount))
    }
    menu()
}
