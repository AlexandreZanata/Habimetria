package vault.ui.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader

private const val PANEL_SHARE = 0.46f

// Full-screen photos of one Inspection, starting at `startId`. With
// `editable` (DRAFT only) a photo can be turned, marked and deleted;
// `onChanged` runs after each change so the screen behind can refresh.
// Back closes it, and so does deleting the last photo.
@Composable
fun PhotoViewer(
    container: AppContainer,
    inspectionId: String,
    photoIds: List<String>,
    startId: String,
    editable: Boolean,
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Hidden at once; the lists around it catch up a moment later.
        var removed by rememberSaveable { mutableStateOf(emptyList<String>()) }
        val data = rememberLoader(inspectionId) { container.session.viewerData(inspectionId) }
        val value = data.value
        BoxWithConstraints(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim).windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val sideways = maxWidth > maxHeight && maxWidth >= 600.dp
            val panel = if (sideways) {
                Modifier.width(320.dp).fillMaxHeight()
            } else {
                Modifier.fillMaxWidth().heightIn(max = maxHeight * PANEL_SHARE)
            }
            Column {
                if (value == null) ViewerBar("", 0, 0, onClose)
                // Also after a change: the photo shown may be out of date.
                ErrorNotice(data.error, Modifier.padding(20.dp), onRetry = data::reload)
                if (value != null) {
                    val ids = photoIds.filter { it !in removed && it in value.photos }
                    LaunchedEffect(ids.isEmpty()) { if (ids.isEmpty()) onClose() }
                    if (ids.isNotEmpty()) {
                        ViewerPhotos(
                            container, value, ids, startId, editable, sideways, panel, onClose,
                            onRemoved = { removed = removed + it; onChanged() },
                            onChanged = { data.reload(); onChanged() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerPhotos(
    container: AppContainer,
    data: ViewerData,
    ids: List<String>,
    startId: String,
    editable: Boolean,
    sideways: Boolean,
    panel: Modifier,
    onClose: () -> Unit,
    onRemoved: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = ids.indexOf(startId).coerceAtLeast(0)) { ids.size }
    val scope = rememberCoroutineScope()
    val state = rememberViewerState()
    val action = rememberActionRunner()
    var zoomed by remember { mutableStateOf(false) }
    val index = pager.currentPage.coerceIn(ids.indices)
    val photo = data.photos.getValue(ids[index])
    val problems = data.problemsOf(photo.id)
    LaunchedEffect(photo.id) { zoomed = false }

    val photos = @Composable { modifier: Modifier ->
        HorizontalPager(pager, modifier, key = { ids.getOrElse(it) { "" } }, userScrollEnabled = !zoomed) { page ->
            ids.getOrNull(page)?.let(data.photos::get)?.let { shown ->
                val description = data.describe(shown, page + 1, ids.size)
                ZoomablePhoto(container.session, shown.id, shown.displayRotation, description, onZoomed = { zoomed = it })
            }
        }
    }
    val details = @Composable {
        ViewerPanel(photo, problems, editable, state, action, panel, onTurn = {
            action.run {
                withContext(Dispatchers.Default) { container.session.turnPhoto(photo) }
                onChanged()
            }
        })
    }
    Column {
        ViewerBar(
            data.place(photo), index + 1, ids.size, onClose,
            onMove = { step -> scope.launch { pager.animateScrollToPage((index + step).coerceIn(ids.indices)) } },
        )
        if (sideways) {
            Row(Modifier.weight(1f)) { photos(Modifier.weight(1f)); details() }
        } else {
            photos(Modifier.weight(1f))
            details()
        }
    }
    if (!editable) return
    ViewerOverlays(container, photo, problems, state, action, onChanged, onDelete = {
        action.run {
            withContext(Dispatchers.Default) { container.session.removePhoto(photo) }
            state.deleting = false
            val next = pageAfterDeletion(ids.size, index)
            if (next != null && next != index) pager.scrollToPage(next)
            onRemoved(photo.id)
        }
    })
}
