package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.ShotCategory
import vault.local.db.LocalRoom
import vault.ui.brand.brand
import vault.ui.components.PrimaryButton
import vault.ui.components.SecondaryButton

// The next missing shot, or where to go once the Room is ready. A photo
// of a problem is always one tap away.
@Composable
internal fun RoomFooter(
    data: RoomData,
    waiting: Boolean,
    enabled: Boolean,
    onPhotograph: (ShotCategory?) -> Unit,
    onOpenRoom: (LocalRoom) -> Unit,
    onReview: () -> Unit,
) {
    val next = roomAction(data.snapshot.rooms, data.room.id)
    val ready = enabled && !waiting
    if (next !is NextAction.Photograph) RoomReady(data.room.label)
    FooterActions(
        primary = { modifier ->
            when {
                waiting -> PrimaryButton(PhotosStrings.waitingPhoto, {}, modifier, Icons.Outlined.PhotoCamera, enabled = false)
                next is NextAction.Photograph -> PrimaryButton(
                    PhotosStrings.photograph(next.shot), { onPhotograph(next.shot) }, modifier, Icons.Outlined.PhotoCamera, ready,
                )
                next is NextAction.OpenRoom ->
                    PrimaryButton(PhotosStrings.goTo(next.room.label), { onOpenRoom(next.room) }, modifier, enabled = ready)
                else -> PrimaryButton(PhotosStrings.reviewAction, onReview, modifier, enabled = ready)
            }
        },
        secondary = { modifier ->
            SecondaryButton(PhotosStrings.photographProblem, { onPhotograph(null) }, modifier, Icons.Outlined.ReportProblem, ready)
        },
    )
}

@Composable
private fun RoomReady(label: String) = Row(
    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.Filled.CheckCircle, null, Modifier.size(20.dp), tint = MaterialTheme.brand.success)
    Text(PhotosStrings.roomReady(label), style = MaterialTheme.typography.titleSmall)
}
