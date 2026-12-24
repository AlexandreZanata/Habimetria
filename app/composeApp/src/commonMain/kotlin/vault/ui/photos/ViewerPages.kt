package vault.ui.photos

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

internal const val MAX_ZOOM = 5f
internal const val DOUBLE_TAP_ZOOM = 2.5f

// Where the viewer goes when the photo at `index` of `count` is deleted:
// the one that takes its place, or the new last one. Null when none is
// left and the viewer closes.
internal fun pageAfterDeletion(count: Int, index: Int): Int? =
    if (count <= 1) null else index.coerceIn(0, count - 2)

// One quarter turn clockwise from what is shown; always 0, 90, 180 or 270.
internal fun nextRotation(degrees: Int): Int = (((degrees / 90 + 1) % 4) + 4) % 4 * 90

// Keeps an enlarged photo from being dragged off the screen.
internal fun boundedPan(pan: Offset, zoom: Float, size: IntSize): Offset {
    val x = size.width * (zoom - 1f) / 2f
    val y = size.height * (zoom - 1f) / 2f
    return Offset(pan.x.coerceIn(-x, x), pan.y.coerceIn(-y, y))
}
