package vault.pdf

import vault.local.PREVIEW_MAX_EDGE
import vault.local.platformScaler

// Room for text, fonts and QR under the 50 MiB Report limit.
private const val PHOTO_BUDGET_BYTES = 44L * 1024 * 1024
private const val EDGE_STEP = 160
// About 200 dots per inch at the standard printed height.
private const val MIN_PRINT_EDGE = 960

// Very large Inspections must still produce their Report after sealing, so
// the printed copies shrink together. Originals and small Reports are untouched.
internal fun withinPdfBudget(photos: List<ByteArray>): List<ByteArray> {
    var prepared = photos
    var edge = PREVIEW_MAX_EDGE - EDGE_STEP
    while (prepared.sumOf { it.size.toLong() } > PHOTO_BUDGET_BYTES && edge >= MIN_PRINT_EDGE) {
        val target = edge
        prepared = photos.map { platformScaler().scaleJpeg(it, target) }
        edge -= EDGE_STEP
    }
    return prepared
}
