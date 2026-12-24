package vault.ui.property

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Lock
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
import vault.local.InspectionCard
import vault.local.STATUS_SEALED
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.inspection.InspectionStrings

// One Inspection of the history. The row opens it; the menu deletes it,
// which is also how a Property becomes empty.
@Composable
internal fun InspectionEntry(title: String, card: InspectionCard, onOpen: () -> Unit, onDelete: () -> Unit) {
    val inspection = card.inspection
    val sealed = inspection.status == STATUS_SEALED
    ActionRow(
        title = title,
        onClick = onOpen,
        icon = if (sealed) Icons.Outlined.Lock else Icons.Outlined.PhotoCamera,
        supporting = if (sealed) {
            TimelineStrings.concluded(card.concludedOn(), hasPdf = card.readyReportId != null)
        } else {
            TimelineStrings.drafted(card)
        },
        trailing = { EntryMenu(Strings.kindTitle(inspection.kind).lowercase(), onDelete) },
    )
}

internal fun InspectionCard.concludedOn(): String? = formatDeviceDate(inspection.sealedAtDevice, deviceUtcOffsetMinutes())

@Composable
private fun EntryMenu(label: String, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Filled.MoreVert, InspectionStrings.options(label)) }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(InspectionStrings.deleteAction, color = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}
