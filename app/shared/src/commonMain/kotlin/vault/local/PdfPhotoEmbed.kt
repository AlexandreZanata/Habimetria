package vault.local

import okio.Buffer

// Android's PDF writer stores every drawn bitmap without photographic
// compression, about 3 MB per real photo. The renderer therefore draws a tiny
// placeholder, and this step puts the prepared JPEG bytes in its place, with
// no second lossy pass. Placement, page content and text stay untouched.

const val PDF_PLACEHOLDER_WIDTH = 7
private const val PLACEHOLDER_BASE_HEIGHT = 1000

// The height is the identity of the photo: position in drawing order.
fun pdfPlaceholderHeight(index: Int): Int = PLACEHOLDER_BASE_HEIGHT + index

// Returns null when the document does not hold each placeholder exactly
// once in the expected shape; the caller then draws the photos itself.
fun embedPdfPhotos(pdf: ByteArray, photos: List<ByteArray>): ByteArray? {
    if (photos.isEmpty()) return pdf
    val table = readPdfTable(pdf) ?: return null
    val starts = table.offsets.filterNotNull().sorted()
    val replaced = BooleanArray(photos.size)
    val out = Buffer().write(pdf, 0, starts.first())
    val moved = arrayOfNulls<Long>(table.offsets.size)
    val numberAt = table.offsets.withIndex().filter { it.value != null }.associate { it.value!! to it.index }
    for ((position, start) in starts.withIndex()) {
        val end = starts.getOrElse(position + 1) { table.start }
        moved[numberAt.getValue(start)] = out.size
        val index = placeholderIndex(pdf, start, end)
        if (index == null || index !in photos.indices) {
            out.write(pdf, start, end - start)
            continue
        }
        if (replaced[index]) return null
        val frame = jpegFrame(photos[index]) ?: return null
        replaced[index] = true
        out.writeJpegObject(numberAt.getValue(start), frame, photos[index])
    }
    if (!replaced.all { it }) return null
    val tableStart = out.size
    out.writeTable(moved)
    val trailer = pdf.indexOfAscii("trailer", table.start).takeIf { it >= 0 } ?: return null
    val pointer = pdf.indexOfAscii("startxref", trailer).takeIf { it >= 0 } ?: return null
    out.write(pdf, trailer, pointer - trailer)
    out.writeUtf8("startxref\n$tableStart\n%%EOF\n")
    return out.readByteArray()
}

private class PdfTable(val start: Int, val offsets: List<Int?>)

// Classic single-section cross-reference table, the shape the platform
// writer produces. Anything else is refused instead of guessed.
private fun readPdfTable(pdf: ByteArray): PdfTable? {
    val pointer = pdf.lastIndexOfAscii("startxref").takeIf { it >= 0 } ?: return null
    val start = pdf.ascii(pointer + 9, pdf.size).trim().substringBefore('\n').trim().toIntOrNull() ?: return null
    if (start !in 0 until pointer || !pdf.startsWithAscii("xref", start)) return null
    val end = pdf.indexOfAscii("trailer", start).takeIf { it >= 0 } ?: return null
    val lines = pdf.ascii(start, end).lines().map { it.trim() }.filter { it.isNotEmpty() }
    val (first, count) = lines.getOrNull(1)?.split(' ')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 } ?: return null
    if (first != 0 || lines.size != count + 2) return null
    val offsets = lines.drop(2).mapIndexed { number, line ->
        val parts = line.split(' ')
        if (parts.size != 3) return null
        if (parts[2] != "n") return@mapIndexed null
        val offset = parts[0].toIntOrNull() ?: return null
        if (offset !in 0 until start || !pdf.startsWithAscii("$number 0 obj", offset)) return null
        offset
    }
    return if (offsets.any { it != null }) PdfTable(start, offsets) else null
}

private fun placeholderIndex(pdf: ByteArray, start: Int, end: Int): Int? {
    val header = pdf.ascii(start, minOf(end, start + MAX_IMAGE_HEADER)).substringBefore("stream", "")
    if (!Regex("/Subtype\\s*/Image\\b").containsMatchIn(header)) return null
    fun number(name: String) = Regex("/$name\\s+(\\d+)").find(header)?.groupValues?.get(1)?.toIntOrNull()
    if (number("Width") != PDF_PLACEHOLDER_WIDTH) return null
    return number("Height")?.minus(PLACEHOLDER_BASE_HEIGHT)
}

private fun Buffer.writeJpegObject(number: Int, frame: JpegFrame, bytes: ByteArray) {
    val space = if (frame.components == 1) "/DeviceGray" else "/DeviceRGB"
    writeUtf8("$number 0 obj\n<</Type /XObject\n/Subtype /Image\n/Width ${frame.width}\n/Height ${frame.height}\n" +
        "/ColorSpace $space\n/BitsPerComponent 8\n/Filter /DCTDecode\n/Length ${bytes.size}>> stream\n")
    write(bytes)
    writeUtf8("\nendstream\nendobj\n")
}

private fun Buffer.writeTable(offsets: Array<Long?>) {
    writeUtf8("xref\n0 ${offsets.size}\n")
    offsets.forEach { offset ->
        writeUtf8(if (offset == null) "0000000000 65535 f \n" else "${offset.toString().padStart(10, '0')} 00000 n \n")
    }
}

private const val MAX_IMAGE_HEADER = 1024
private fun ByteArray.ascii(from: Int, to: Int): String = decodeToString(from, to)
private fun ByteArray.startsWithAscii(text: String, at: Int): Boolean =
    at >= 0 && at + text.length <= size && text.indices.all { this[at + it] == text[it].code.toByte() }
private fun ByteArray.indexOfAscii(text: String, from: Int = 0): Int =
    (from..size - text.length).firstOrNull { startsWithAscii(text, it) } ?: -1
private fun ByteArray.lastIndexOfAscii(text: String): Int =
    (size - text.length downTo 0).firstOrNull { startsWithAscii(text, it) } ?: -1
