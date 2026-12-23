package vault.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.local.db.LocalRoom
import vault.ui.Strings
import vault.ui.components.PanelCard
import vault.ui.components.QuietButton
import vault.ui.components.ScreenSpacing
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// Photos that stop finishing, one by one, with the two ways out: take it
// again in its Room, or delete it.
@Composable
internal fun DamagedPhotos(
    data: ReviewData,
    photos: List<LocalEvidence>,
    enabled: Boolean,
    onOpenRoom: (LocalRoom) -> Unit,
    onDelete: (LocalEvidence) -> Unit,
) {
    Column(verticalArrangement = ScreenSpacing) {
        SectionTitle(ReviewStrings.damaged)
        if (photos.any(data::hasRoom)) SupportingText(ReviewStrings.damagedHint)
        photos.forEach { photo ->
            val room = data.snapshot.rooms.firstOrNull { it.room.id == photo.roomId }?.room
            PanelCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ReviewStrings.photoOf(room?.label, photo.sequence), style = MaterialTheme.typography.titleSmall)
                    ShotCategory.parse(photo.shotCategory)?.let { SupportingText(Strings.shot(it)) }
                    if (room == null) SupportingText(ReviewStrings.withoutRoomHint)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (room != null) {
                        QuietButton(ReviewStrings.openRoom, { onOpenRoom(room) }, icon = Icons.Outlined.PhotoCamera, enabled = enabled)
                    }
                    QuietButton(
                        ReviewStrings.deletePhoto, { onDelete(photo) },
                        icon = Icons.Outlined.DeleteOutline, enabled = enabled, destructive = true,
                    )
                }
            }
        }
    }
}
