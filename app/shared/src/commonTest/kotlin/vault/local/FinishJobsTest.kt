package vault.local

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class FinishJobsTest {
    private val fixture = FinishFixture()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterTest fun close() {
        scope.cancel()
        fixture.close()
    }

    private suspend fun FinishJobs.settled(inspectionId: String): FinishState =
        state(inspectionId).first { it !is FinishState.Running && it !is FinishState.Idle }

    @Test fun repeatedTapsRunOneJobThatScreensOnlyObserve() = runTest {
        val inspection = fixture.draft()
        val open = CompletableDeferred<Unit>()
        val renderer = ScriptedRenderer { open.await() }
        val jobs = FinishJobs(scope, fixture.finisher, renderer)
        assertEquals(FinishState.Idle, jobs.state(inspection).value)
        repeat(5) { jobs.finish(inspection); jobs.generate(inspection) }
        val drawing = jobs.state(inspection).first { it is FinishState.Running && it.pages > 0 && it.page == it.pages }
        assertEquals(FinishStage.RENDERING, (drawing as FinishState.Running).stage)
        jobs.finish(inspection)
        open.complete(Unit)
        val ready = assertIs<FinishState.Ready>(jobs.settled(inspection))
        assertEquals(listOf(ready.report), fixture.reportRows(inspection))
        assertEquals(1, renderer.calls)
    }

    @Test fun inspectionsRunIndependently() = runTest {
        val first = fixture.draft()
        val second = fixture.draft(photos = 0)
        val jobs = FinishJobs(scope, fixture.finisher, ScriptedRenderer())
        jobs.finish(first); jobs.finish(second)
        assertIs<FinishState.Ready>(jobs.settled(first))
        assertEquals(listOf(SEAL_EMPTY), assertIs<FinishState.Blocked>(jobs.settled(second)).reasons)
    }

    @Test fun aFailureWaitsForTheUserAndThenRetries() = runTest {
        val inspection = fixture.draft()
        val renderer = ScriptedRenderer { error("broken") }
        val jobs = FinishJobs(scope, fixture.finisher, renderer)
        jobs.finish(inspection)
        assertEquals(FinishState.Failed(ReportFailure.OTHER, concluded = true), jobs.settled(inspection))
        assertEquals(1, renderer.calls, "nothing retries by itself")
        renderer.onRender = {}
        jobs.generate(inspection)
        val report = assertIs<FinishState.Ready>(jobs.state(inspection).first { it is FinishState.Ready }).report
        assertEquals(listOf(report), fixture.reportRows(inspection))
        jobs.forget(inspection)
        assertEquals(FinishState.Idle, jobs.state(inspection).value)
    }

    @Test fun cancellingEndsTheJobAndAllowsAnother() = runTest {
        val inspection = fixture.draft()
        val renderer = ScriptedRenderer { awaitCancellation() }
        val jobs = FinishJobs(scope, fixture.finisher, renderer)
        jobs.finish(inspection)
        jobs.state(inspection).first { it is FinishState.Running && it.pages > 0 }
        jobs.forget(inspection)
        assertIs<FinishState.Running>(jobs.state(inspection).value)
        jobs.cancel(inspection)
        assertEquals(FinishState.Failed(ReportFailure.CANCELLED, concluded = true), jobs.settled(inspection))
        assertEquals(REPORT_FAILED, fixture.reportRows(inspection).single().status)
        renderer.onRender = {}
        jobs.generate(inspection)
        assertIs<FinishState.Ready>(jobs.state(inspection).first { it is FinishState.Ready })
    }

    @Test fun closingTheScopeLeavesNothingRunning() = runTest {
        val inspection = fixture.draft()
        val jobs = FinishJobs(scope, fixture.finisher, ScriptedRenderer { awaitCancellation() })
        jobs.finish(inspection)
        jobs.state(inspection).first { it is FinishState.Running && it.pages > 0 }
        scope.cancel()
        assertEquals(FinishState.Failed(ReportFailure.CANCELLED, concluded = true), jobs.settled(inspection))
        assertEquals(REPORT_FAILED, fixture.reportRows(inspection).single().status)

        // A scope that is already closed never starts the block.
        val late = fixture.draft()
        jobs.finish(late)
        assertEquals(FinishState.Failed(ReportFailure.CANCELLED, concluded = false), jobs.settled(late))
        assertEquals(STATUS_DRAFT, fixture.status(late))
    }

    @Test fun aFailureBeforeSealingIsNotAConcludedInspection() = runTest {
        val jobs = FinishJobs(scope, fixture.finisher, ScriptedRenderer())
        jobs.finish("missing")
        assertEquals(FinishState.Failed(ReportFailure.OTHER, concluded = false), jobs.settled("missing"))
    }
}
