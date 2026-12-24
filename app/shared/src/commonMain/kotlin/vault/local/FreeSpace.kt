package vault.local

// Free bytes where the app stores its files, or null when the platform
// cannot tell. Unknown never blocks: writing then decides.
fun interface FreeSpace {
    fun bytes(): Long?
}

// Receipt, declaration index and database journal written beside the PDF.
private const val WORKING_BYTES = 16L * 1024 * 1024

// Checked before rendering, which can take minutes and would otherwise
// fail on its very last write.
internal fun FreeSpace.requireRoomForPdf(photoSizes: List<Long>) {
    val available = bytes() ?: return
    val needed = estimatedPdfBytes(photoSizes) + WORKING_BYTES
    if (available < needed) throw NotEnoughSpaceException(needed, available)
}
