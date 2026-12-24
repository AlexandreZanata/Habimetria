package vault.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.ForwardingFileSystem
import okio.Path
import okio.Source
import kotlin.test.*

class ReportFailureTest {
    private var available: Long? = null
    private val fixture = FinishFixture(freeSpace = { available })
    private val reports = fixture.session.reports

    @AfterTest fun close() = fixture.close()

    private suspend fun sealed(): String = fixture.draft().also { fixture.session.sealer.seal(it) }

    // Stands for java.lang.OutOfMemoryError, matched by name in common code.
    private class OutOfMemoryError : Error("Failed to allocate a 48 byte allocation")

    @Test fun anErrorWhileDrawingIsReportedAsAnExceptionAndFailsTheRow() = runTest {
        val inspection = sealed()
        val failure = assertFailsWith<RenderingErrorException> {
            reports.generate(inspection, ScriptedRenderer { throw OutOfMemoryError() })
        }
        assertEquals(ReportFailure.OUT_OF_MEMORY, reportFailureOf(failure))
        assertEquals(REPORT_FAILED, fixture.reportRows(inspection).single().status)
    }

    @Test fun runningOutOfMemoryWhileCheckingIsNotTampering() = runTest {
        val inspection = sealed()
        val report = reports.generate(inspection, ScriptedRenderer())
        val session = fixture.session
        val crowded = object : ForwardingFileSystem(fixture.fs) {
            override fun source(file: Path): Source =
                if (file.name == "${report.id}.pdf") throw OutOfMemoryError() else super.source(file)
        }
        val checking = ReportGenerator(session.db, session.filesDir, session.originals, session.derivatives, session.signer, crowded)
        assertEquals(ReportFailure.OUT_OF_MEMORY, reportFailureOf(assertFailsWith<Exception> { checking.verify(report.id) }))
        assertEquals(ReportFailure.OUT_OF_MEMORY,
            reportFailureOf(assertFailsWith<Exception> { checking.generate(inspection, ScriptedRenderer()) }))
        assertEquals(REPORT_READY, fixture.reportRows(inspection).single().status)
    }

    @Test fun aCancelledCallerLeavesTheRowFailed() = runTest {
        val inspection = sealed()
        val drawing = CompletableDeferred<Unit>()
        val job = launch { reports.generate(inspection, ScriptedRenderer { drawing.complete(Unit); awaitCancellation() }) }
        drawing.await()
        job.cancelAndJoin()
        assertEquals(REPORT_FAILED, fixture.reportRows(inspection).single().status)
        assertEquals(REPORT_READY, reports.generate(inspection, ScriptedRenderer()).status)
    }

    @Test fun aLostSealingKeyIsToldApartAndCreatesNoRow() = runTest {
        val inspection = sealed()
        val session = fixture.session
        val other = ReportGenerator(session.db, session.filesDir, session.originals, session.derivatives,
            platformSigner("${fixture.directory}/reinstalled"))
        val renderer = ScriptedRenderer()
        val failure = assertFailsWith<SigningKeyLostException> { other.generate(inspection, renderer) }
        assertEquals(ReportFailure.SIGNING_KEY_LOST, reportFailureOf(failure))
        assertEquals(0, renderer.calls)
        assertEquals(emptyList(), fixture.reportRows(inspection))
    }

    @Test fun missingSpaceIsFoundBeforeRendering() = runTest {
        val inspection = sealed()
        val renderer = ScriptedRenderer()
        available = 1_000_000
        val failure = assertFailsWith<NotEnoughSpaceException> { reports.generate(inspection, renderer) }
        assertEquals(ReportFailure.NO_SPACE, reportFailureOf(failure))
        assertTrue(failure.needed > failure.available)
        assertEquals(0, renderer.calls)
        available = failure.needed
        assertEquals(REPORT_READY, reports.generate(inspection, renderer).status)
    }

    @Test fun aFailedNewVersionNeverHidesTheValidReport() = runTest {
        val inspection = sealed()
        assertNull(reports.latestReady(inspection))
        val first = reports.generate(inspection, ScriptedRenderer())
        assertFailsWith<IllegalStateException> {
            reports.generate(inspection, ScriptedRenderer { error("broken") }, newVersion = true)
        }
        assertEquals(listOf(REPORT_FAILED, REPORT_READY), fixture.reportRows(inspection).map { it.status })
        assertEquals(first, reports.latestReady(inspection))
        val second = reports.generate(inspection, ScriptedRenderer())
        assertEquals(second, reports.latestReady(inspection))
    }

    @Test fun causesAreNamedForTheInterface() {
        assertEquals(ReportFailure.NO_SPACE, reportFailureOf(okio.IOException("write failed: ENOSPC (No space left on device)")))
        assertEquals(ReportFailure.PHOTO_MISSING, reportFailureOf(IncompleteReportException(listOf("ev"))))
        assertEquals(ReportFailure.REPORT_ALTERED, reportFailureOf(AlteredReportException()))
        assertEquals(ReportFailure.CANCELLED, reportFailureOf(CancellationException("left")))
        assertEquals(ReportFailure.OTHER, reportFailureOf(IllegalStateException()))
    }
}
