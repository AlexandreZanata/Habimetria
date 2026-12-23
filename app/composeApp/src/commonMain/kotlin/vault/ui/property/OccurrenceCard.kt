package vault.ui.property

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vault.local.CaptureTarget
import vault.local.OccurrenceRow
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceTime
import vault.ui.AppContainer
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState
import vault.ui.components.BusyStatus
import vault.ui.components.PanelCard
import vault.ui.components.QuietButton
import vault.ui.components.StoredPhoto
import vault.ui.components.SupportingText
import vault.ui.photos.CaptureFailureNotice

private val ThumbnailSize = 88.dp

// One recorded problem. The text is final; photos can still be added, and
// the whole record can be deleted.
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OccurrenceCard(
    container: AppContainer,
    row: OccurrenceRow,
    photoBusy: Boolean,
    onPhotograph: () -> Unit,
    onDelete: () -> Unit,
    onView: (photoId: String) -> Unit,
) {
    val offset = remember { deviceUtcOffsetMinutes() }
    val total = row.attachments.size
    val capture by container.capture.state.collectAsState()
    val savingHere = (capture as? CaptureState.Taking)?.request?.isFor(row) == true
    PanelCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(row.title, style = MaterialTheme.typography.titleMedium)
            SupportingText(OccurrenceStrings.registeredOn(formatDeviceTime(row.createdAtDevice, offset)))
        }
        row.body?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (total > 0) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.attachments.forEachIndexed { index, photo ->
                    StoredPhoto(
                        container.session, photo.id, OccurrenceStrings.photo(index + 1, total, row.title),
                        Modifier.size(ThumbnailSize).clip(MaterialTheme.shapes.small)
                            .clickable(onClickLabel = OccurrenceStrings.openPhoto, role = Role.Button) { onView(photo.id) },
                    )
                }
            }
        }
        CaptureFailureNotice(container) { it.isFor(row) }
        if (savingHere) BusyStatus(OccurrenceStrings.savingPhoto)
        QuietButton(
            if (total == 0) OccurrenceStrings.addPhoto else OccurrenceStrings.addAnotherPhoto,
            onPhotograph, icon = Icons.Outlined.PhotoCamera, enabled = !photoBusy,
        )
        QuietButton(OccurrenceStrings.delete, onDelete, icon = Icons.Outlined.Delete, enabled = !photoBusy, destructive = true)
    }
}

private fun CaptureRequest.isFor(row: OccurrenceRow) = target == CaptureTarget.OCCURRENCE && ownerId == row.id
