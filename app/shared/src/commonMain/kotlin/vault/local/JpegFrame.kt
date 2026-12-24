package vault.local

// Pixel size and channel count read from the JPEG frame header, without
// decoding the picture. Null for anything a PDF reader may not accept.
internal data class JpegFrame(val width: Int, val height: Int, val components: Int)

internal fun jpegFrame(bytes: ByteArray): JpegFrame? {
    fun at(index: Int) = bytes[index].toInt() and 0xFF
    if (bytes.size < 4 || at(0) != 0xFF || at(1) != 0xD8) return null
    var position = 2
    while (position + 9 < bytes.size) {
        if (at(position) != 0xFF) return null
        val marker = at(position + 1)
        if (marker == 0xFF) { position++; continue }
        val length = (at(position + 2) shl 8) or at(position + 3)
        if (length < 2) return null
        // Baseline, extended and progressive frames; other codings are rare.
        if (marker in 0xC0..0xC2) {
            val height = (at(position + 5) shl 8) or at(position + 6)
            val width = (at(position + 7) shl 8) or at(position + 8)
            val components = at(position + 9)
            return JpegFrame(width, height, components)
                .takeIf { at(position + 4) == 8 && width > 0 && height > 0 && (components == 1 || components == 3) }
        }
        if (marker == 0xDA || marker == 0xD9) return null
        position += 2 + length
    }
    return null
}
