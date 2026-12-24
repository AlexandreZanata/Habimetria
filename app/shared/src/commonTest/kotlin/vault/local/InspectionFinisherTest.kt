package vault.local

import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import vault.local.db.LocalReport
import kotlin.test.*

class InspectionFinisherTest {
    private val fixture = FinishFixture()
    private val finisher = fixture.finisher

    @AfterTest fun close() = fixture.close()

    @Test fun sealsThenRendersInOrder() = runTest {
        val inspection = fixture.draft()
        val steps = mutableListOf<String>()
        val outcome = finisher.finish(inspection, ScriptedRenderer(), { steps += it.name }, { done, total -> steps += "$done/$total" })
        val report = assertIs<FinishOutcome.Completed>(outcome).report
        assertEquals(listOf("CHECKING", "SEALING", "RENDERING", "1/${steps.size - 3}"), steps.take(4))
        assertEquals(STATUS_SEALED, fixture.status(inspection))
        assertTrue(fixture.session.reports.verify(report.id).allOk())
    }

    @Test fun aFailedPdfIsRetriedOnTheSameManifestAndReport() = runTest {
        val inspection = fixture.draft()
        val failed = assertIs<FinishOutcome.SealedWithoutPdf>(finisher.finish(inspection, ScriptedRenderer { error("broken") }))
        assertEquals("broken", failed.cause.message)
        assertEquals(STATUS_SEALED, fixture.status(inspection))
        val row = fixture.reportRows(inspection).single()

        val completed = assertIs<FinishOutcome.Completed>(finisher.finish(inspection, ScriptedRenderer()))
        assertEquals(row.id, completed.report.id)
        assertEquals(failed.manifest, fixture.manifest(inspection))
    }

    @Test fun aRowLeftRenderingByADeadProcessIsReused() = runTest {
        val inspection = fixture.draft()
        val session = fixture.session
        val manifest = (session.sealer.seal(inspection) as SealOutcome.Sealed).manifest
        val interrupted = LocalReport("rep_dead", inspection, manifest.id, manifest.canonicalSha256, REPORT_RENDERING, null, null,
            null, manifest.signerKeyId, SEAL_ALGORITHM, false, "2026-12-22T12:00:00Z", null)
        session.db.reportDao().insert(interrupted)
        val report = assertIs<FinishOutcome.Completed>(finisher.finish(inspection, ScriptedRenderer())).report
        assertEquals("rep_dead", report.id)
        assertEquals(listOf(report), fixture.reportRows(inspection))
    }

    @Test fun twoCallsAtOnceGiveOneManifestAndOneReport() = runTest {
        val inspection = fixture.draft()
        val renderer = ScriptedRenderer()
        val reports = List(2) { async(Dispatchers.Default) { finisher.finish(inspection, renderer) } }.awaitAll()
            .map { assertIs<FinishOutcome.Completed>(it).report }
        assertEquals(1, reports.distinct().size)
        assertEquals(1, renderer.calls)
        assertEquals(1, fixture.reportRows(inspection).size)
    }

    @Test fun blockedInspectionsStayDraft() = runTest {
        val renderer = ScriptedRenderer()
        val empty = fixture.draft(photos = 0)
        assertEquals(listOf(SEAL_EMPTY), assertIs<FinishOutcome.Blocked>(finisher.finish(empty, renderer)).reasons)
        val technical = fixture.draft(technical = true)
        val blocked = assertIs<FinishOutcome.Blocked>(finisher.finish(technical, renderer))
        assertEquals(ReportField.PURPOSE, blocked.eligibility?.reportIssues?.first()?.field)
        assertEquals(listOf(SEAL_REQUIRED), assertIs<FinishOutcome.Blocked>(finisher.generate(technical, renderer)).reasons)
        listOf(empty, technical).forEach { assertEquals(STATUS_DRAFT, fixture.status(it)) }
        assertEquals(0, renderer.calls)
    }

    @Test fun leavingDuringTheCheckKeepsTheDraftEditable() = runTest {
        val inspection = fixture.draft()
        assertTrue(cancelledAt(FinishStage.CHECKING, inspection).isCancelled)
        assertEquals(STATUS_DRAFT, fixture.status(inspection))
        assertNull(fixture.manifest(inspection))
        fixture.repository.addRoom(inspection, "Cozinha")
    }

    @Test fun leavingWhileSealingCompletesTheSealAndNothingElse() = runTest {
        val inspection = fixture.draft()
        assertTrue(cancelledAt(FinishStage.SEALING, inspection).isCancelled)
        assertEquals(STATUS_SEALED, fixture.status(inspection))
        assertNotNull(fixture.manifest(inspection))
        assertEquals(emptyList(), fixture.reportRows(inspection))
    }

    @Test fun aRendererThatStopsByItselfIsStillACancellation() = runTest {
        val inspection = fixture.draft()
        lateinit var job: Job
        val renderer = ScriptedRenderer { isCancelled ->
            job.cancel()
            if (isCancelled()) throw RenderCancelledException()
        }
        var outcome: FinishOutcome? = null
        job = launch(start = CoroutineStart.LAZY) { outcome = finisher.finish(inspection, renderer) }
        job.join()
        assertTrue(job.isCancelled)
        assertNull(outcome)
        assertEquals(REPORT_FAILED, fixture.reportRows(inspection).single().status)
    }

    @Test fun aValidReportIsReturnedInsteadOfRetryingAFailedVersion() = runTest {
        val inspection = fixture.draft()
        val first = assertIs<FinishOutcome.Completed>(finisher.finish(inspection, ScriptedRenderer())).report
        val broken = ScriptedRenderer { error("broken") }
        assertIs<FinishOutcome.SealedWithoutPdf>(finisher.generate(inspection, broken, newVersion = true))
        assertEquals(first, assertIs<FinishOutcome.Completed>(finisher.finish(inspection, broken)).report)
        assertEquals(1, broken.calls)

        // Once the file no longer matches its receipt, the failed row is used.
        fixture.fs.write(fixture.session.reports.pdfPath(first.id).toPath()) { writeUtf8("altered") }
        assertEquals(2, assertIs<FinishOutcome.Completed>(finisher.finish(inspection, ScriptedRenderer())).report.versionNumber)
    }

    private suspend fun cancelledAt(stage: FinishStage, inspectionId: String): Job = coroutineScope {
        lateinit var job: Job
        job = launch(start = CoroutineStart.LAZY) {
            finisher.finish(inspectionId, ScriptedRenderer(), onStage = { if (it == stage) job.cancel() })
        }
        job.join()
        job
    }
}
