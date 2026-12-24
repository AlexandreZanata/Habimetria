package vault.ui.compare

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

private const val MAX_ZOOM = 5f
private const val ZOOM_STEP = 1.5f

// One zoom for both photos, so the same spot is enlarged on each side.
@Stable
internal class CompareZoom {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    // Size of the box one photo is drawn in.
    var viewport: Size = Size.Zero
        set(value) {
            field = value
            offset = clampPan(offset, value, scale)
        }

    val canZoomIn: Boolean get() = scale < MAX_ZOOM
    val canZoomOut: Boolean get() = scale > 1f

    fun transform(zoom: Float, pan: Offset) {
        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
        offset = clampPan(offset + pan, viewport, scale)
    }

    fun zoomIn() = transform(ZOOM_STEP, Offset.Zero)

    fun zoomOut() = transform(1 / ZOOM_STEP, Offset.Zero)
}

// Keeps the enlarged photo covering its box: it can never be dragged away.
internal fun clampPan(offset: Offset, viewport: Size, scale: Float): Offset {
    if (scale <= 1f) return Offset.Zero
    val x = viewport.width * (scale - 1f) / 2f
    val y = viewport.height * (scale - 1f) / 2f
    return Offset(offset.x.coerceIn(-x, x), offset.y.coerceIn(-y, y))
}
