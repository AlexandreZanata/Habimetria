package vault.local

import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PdfPhotoEmbedTest {
    private val photo = pdfTestPhoto()

    private fun image(number: Int, width: Int, height: Int) =
        "$number 0 obj\n<</Type /XObject\n/Subtype /Image\n/Width $width\n/Height $height\n" +
            "/ColorSpace /DeviceRGB\n/BitsPerComponent 8\n/Filter /FlateDecode\n/Length 3>> stream\nabc\nendstream\nendobj\n"

    // Same object and table layout as the platform writer.
    private fun document(vararg objects: String): ByteArray {
        val out = Buffer().writeUtf8("%PDF-1.4\n")
        val offsets = objects.map { body -> out.size.also { out.writeUtf8(body) } }
        val start = out.size
        out.writeUtf8("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { out.writeUtf8("${it.toString().padStart(10, '0')} 00000 n \n") }
        out.writeUtf8("trailer\n<</Size ${objects.size + 1}\n/Root 1 0 R>>\nstartxref\n$start\n%%EOF\n")
        return out.readByteArray()
    }

    private val catalog = "1 0 obj\n<</Type /Catalog>>\nendobj\n"

    @Test fun jpegHeaderGivesSizeWithoutDecoding() {
        assertEquals(JpegFrame(80, 120, 3), jpegFrame(photo))
        assertNull(jpegFrame(byteArrayOf(1, 2, 3, 4, 5)))
        assertNull(jpegFrame(photo.copyOf(30)))
    }

    @Test fun eachPlaceholderBecomesItsPhotoAndTheTableStaysExact() {
        val qr = image(3, 400, 400)
        val source = document(catalog, image(2, PDF_PLACEHOLDER_WIDTH, pdfPlaceholderHeight(1)), qr,
            image(4, PDF_PLACEHOLDER_WIDTH, pdfPlaceholderHeight(0)))
        val second = photo + byteArrayOf(0)
        val result = assertNotNull(embedPdfPhotos(source, listOf(photo, second)))
        val text = result.decodeToString()
        assertEquals(2, Regex("/Filter /DCTDecode").findAll(text).count())
        assertTrue(text.contains(qr), "other images keep their bytes")
        val start = text.substringAfterLast("startxref\n").substringBefore('\n').toInt()
        val latin = result.map { (it.toInt() and 0xFF).toChar() }.joinToString("")
        assertTrue(latin.startsWith("xref\n0 5\n", start))
        latin.substring(start).lines().drop(3).take(4).forEachIndexed { index, line ->
            assertTrue(latin.startsWith("${index + 1} 0 obj\n", line.take(10).toInt()), "object ${index + 1}")
        }
        // Object 2 carries photo 1 and object 4 carries photo 0, byte for byte.
        fun stream(number: Int, size: Int): ByteArray {
            val at = latin.indexOf(">> stream\n", latin.indexOf("\n$number 0 obj\n")) + 10
            return result.copyOfRange(at, at + size)
        }
        assertContentEquals(second, stream(2, second.size))
        assertContentEquals(photo, stream(4, photo.size))
    }

    @Test fun unexpectedDocumentsAreRefusedInsteadOfGuessed() {
        val slot = image(2, PDF_PLACEHOLDER_WIDTH, pdfPlaceholderHeight(0))
        assertNull(embedPdfPhotos(document(catalog), listOf(photo)), "missing placeholder")
        assertNull(embedPdfPhotos(document(catalog, slot, slot.replaceFirst("2 0", "3 0")), listOf(photo)), "repeated placeholder")
        assertNull(embedPdfPhotos(document(catalog, slot), listOf(byteArrayOf(1, 2, 3))), "not a JPEG")
        assertNull(embedPdfPhotos("%PDF-1.7 compressed xref".encodeToByteArray(), listOf(photo)), "unknown structure")
        val plain = document(catalog)
        assertContentEquals(plain, embedPdfPhotos(plain, emptyList()))
    }
}
