package vault.ui.start

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.Strings
import vault.ui.components.ChipGroup
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// Last question. The suggestions stay in place while the list of added
// Rooms grows below them, so quick taps never hit the wrong name.
@Composable
internal fun RoomsQuestion(
    property: Pair<String, String?>,
    suggestions: List<String>,
    rooms: List<String>,
    busy: Boolean,
    error: String?,
    onChange: ((StartAnswers) -> StartAnswers) -> Unit,
    onStart: () -> Unit,
) {
    // Null is closed, blank names a new Room, otherwise the Room being renamed.
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    val offers = remember(suggestions, rooms) { roomOffers(suggestions, rooms) }
    ScrollScreen(
        footer = {
            if (rooms.isEmpty()) SupportingText(StartStrings.roomsReason)
            ErrorNotice(error)
            PrimaryButton(
                if (busy) Strings.saving else StartStrings.startPhotos(rooms.size),
                onStart, enabled = rooms.isNotEmpty() && !busy,
            )
        },
    ) {
        ScreenHeading(StartStrings.roomsTitle, StartStrings.roomsBody)
        PropertyInQuestion(property.first, property.second)
        ChipGroup {
            offers.forEach { label -> OfferChip(label, enabled = !busy) { onChange { it.addRoom(label) } } }
        }
        SecondaryButton(StartStrings.otherRoom, { naming = "" }, icon = Icons.Filled.Add, enabled = !busy)
        if (rooms.isNotEmpty()) {
            SectionTitle(
                StartStrings.roomsAdded(rooms.size),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            RowsCard {
                rooms.forEachIndexed { index, label ->
                    if (index > 0) RowDivider()
                    AddedRoomRow(
                        label, enabled = !busy,
                        onRename = { naming = label },
                        onRemove = { onChange { it.removeRoom(label) } },
                    )
                }
            }
        }
    }
    naming?.let { current ->
        RoomNameSheet(
            title = if (current.isEmpty()) RoomStrings.addTitle else RoomStrings.renameTitle,
            initial = current,
            confirmLabel = if (current.isEmpty()) Strings.add else Strings.save,
            existing = rooms,
            onConfirm = { name -> onChange { if (current.isEmpty()) it.addRoom(name) else it.renameRoom(current, name) } },
            onDismiss = { naming = null },
        )
    }
}

@Composable
private fun OfferChip(label: String, enabled: Boolean, onClick: () -> Unit) = AssistChip(
    onClick = onClick,
    enabled = enabled,
    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
    shape = MaterialTheme.shapes.small,
    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = RoomStrings.addNamed(label) },
)
