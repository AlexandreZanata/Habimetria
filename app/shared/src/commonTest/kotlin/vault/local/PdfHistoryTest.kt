package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The layout version is presentation. A Report that is READY with an older
// layout keeps its bytes and every check it already passed.
class PdfHistoryTest {
    @Test
    fun readyReportOfAnEarlierLayoutIsKeptAndStillVerifies() = runTest {
        val (db, session, signer) = sealedHarness(1)
        val inspection = db.inspectionDao().listAll().single().id
        val generator = ReportGenerator(db, session.filesDir, session.originals, session.derivatives, signer)
        val earlier = "%PDF Layout local-pdf/v5".encodeToByteArray()
        val old = generator.generate(inspection, FixedBytes(earlier))
        val current = FixedBytes("%PDF Layout $PDF_LAYOUT_VERSION".encodeToByteArray())
        assertEquals(old, generator.generate(inspection, current))
        assertEquals(0, current.calls)
        assertTrue(generator.verify(old.id).allOk())
        val imported = importPackageZip(generator.exportZip(old.id), session.filesDir)
        assertTrue(PackageVerifier(signer).verify(imported).accepted())

        val new = generator.generate(inspection, current, newVersion = true)
        assertEquals(1, current.calls)
        assertTrue(generator.verify(new.id).allOk() && generator.verify(old.id).allOk())
        assertContentEquals(earlier, FileSystem.SYSTEM.read(generator.pdfPath(old.id).toPath()) { readByteArray() })
        db.close()
    }

    private class FixedBytes(private val bytes: ByteArray) : PlanRenderer {
        var calls = 0
            private set

        override suspend fun render(
            pages: List<RenderPage>, loadPhoto: suspend (String) -> ByteArray?, onProgress: (Int, Int) -> Unit, isCancelled: () -> Boolean,
        ): ByteArray = bytes.also { calls++ }
    }
}
