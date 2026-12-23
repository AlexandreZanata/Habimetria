package vault.ui.property

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vault.local.LocalSession
import vault.local.OccurrenceRow
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceTime
import vault.ui.brand.brand
import vault.ui.photos.ViewerBar
import vault.ui.photos.ZoomablePhoto

// The photos of one recorded problem, full screen and read-only.
@Composable
internal fun OccurrencePhotoViewer(
    session: LocalSession,
    row: OccurrenceRow,
    photoId: String,
    onShow: (photoId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val photos = row.attachments
    val index = photos.indexOfFirst { it.id == photoId }
    val photo = photos.getOrNull(index) ?: return
    val takenAt = remember(photo) { formatDeviceTime(photo.capturedAtDevice, deviceUtcOffsetMinutes()) }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim).windowInsetsPadding(WindowInsets.safeDrawing)) {
            ViewerBar(
                row.title, index + 1, photos.size, onDismiss,
                onMove = { step -> photos.getOrNull(index + step)?.let { onShow(it.id) } },
            )
            Box(Modifier.weight(1f)) {
                ZoomablePhoto(session, photo.id, rotation = 0, OccurrenceStrings.photo(index + 1, photos.size, row.title), onZoomed = {})
            }
            Text(
                OccurrenceStrings.takenOn(takenAt), Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                color = MaterialTheme.brand.onChrome, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
