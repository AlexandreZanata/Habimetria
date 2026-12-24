package vault.ui.photos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import vault.local.LocalSession
import vault.ui.components.StoredPhoto

// Pinch or double tap to look closer. At normal size a drag belongs to
// the pager; once enlarged it moves the photo, and `onZoomed` tells the
// pager to keep still.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ZoomablePhoto(session: LocalSession, photoId: String, rotation: Int, description: String, onZoomed: (Boolean) -> Unit) {
    var zoom by remember(photoId, rotation) { mutableFloatStateOf(1f) }
    var pan by remember(photoId, rotation) { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val report by rememberUpdatedState(onZoomed)

    fun show(newZoom: Float, newPan: Offset) {
        zoom = newZoom.coerceIn(1f, MAX_ZOOM)
        pan = boundedPan(newPan, zoom, size)
        report(zoom > 1f)
    }
    val toggle by rememberUpdatedState({ if (zoom > 1f) show(1f, Offset.Zero) else show(DOUBLE_TAP_ZOOM, Offset.Zero) })
    val transform = rememberTransformableState { change, moved, _ -> show(zoom * change, pan + moved) }

    Box(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { size = it }
            .pointerInput(photoId) { detectTapGestures(onDoubleTap = { toggle() }) }
            .transformable(transform, canPan = { zoom > 1f })
            .semantics {
                val label = if (zoom > 1f) PhotosStrings.zoomOut else PhotosStrings.zoomIn
                customActions = listOf(CustomAccessibilityAction(label) { toggle(); true })
            },
    ) {
        StoredPhoto(
            session, photoId, description,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = pan.x
                translationY = pan.y
            },
            rotation = rotation, large = true, onScrim = true,
        )
    }
}
