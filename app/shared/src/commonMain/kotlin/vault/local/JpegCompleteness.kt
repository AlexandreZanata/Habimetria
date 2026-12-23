package vault.local

// A camera killed mid-write leaves a truncated file. The end marker must
// appear after the image data starts: an EXIF thumbnail carries its own
// end marker, and some cameras append data after the real one.
internal fun isCompleteJpeg(bytes: ByteArray): Boolean {
    val data = jpegScanStart(bytes) ?: return false
    for (at in data until bytes.size - 1) {
        if (bytes[at] == MARKER && bytes[at + 1] == END_OF_IMAGE) return true
    }
    return false
}

private fun jpegScanStart(bytes: ByteArray): Int? {
    if (bytes.size < 4 || bytes[0] != MARKER || bytes[1] != START_OF_IMAGE) return null
    var at = 2
    while (at + 4 <= bytes.size && bytes[at] == MARKER) {
        val length = (bytes[at + 2].toInt() and 255) * 256 + (bytes[at + 3].toInt() and 255)
        if (length < 2) return null
        if (bytes[at + 1] == START_OF_SCAN) return at + 2 + length
        at += 2 + length
    }
    return null
}

private const val MARKER = 0xFF.toByte()
private const val START_OF_IMAGE = 0xD8.toByte()
private const val START_OF_SCAN = 0xDA.toByte()
private const val END_OF_IMAGE = 0xD9.toByte()
