package vault.ui.concluded

import vault.local.FinishStage
import vault.local.FinishState
import vault.local.ReportFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportStatusTest {
    private val v1 = report("rep_1", 1)
    private val v2 = report("rep_2", 2)

    @Test
    fun aStoredPdfIsReadyAfterARestart() {
        assertEquals(ReportStatus.Ready(v1), reportStatus(FinishState.Idle, v1))
        assertEquals(ReportStatus.NotGenerated, reportStatus(FinishState.Idle, null))
    }

    // The page exists only after concluding, so this answers "Gerar PDF"
    // when the frozen data is gone. Silence would look like a dead button.
    @Test
    fun aPdfThatCannotEvenStartIsAFailure() {
        assertEquals(ReportStatus.Failed(ReportFailure.OTHER), reportStatus(FinishState.Blocked(emptyList()), null))
        assertEquals(ReportStatus.Ready(v1), reportStatus(FinishState.Blocked(emptyList()), v1))
    }

    @Test
    fun aPdfThatJustFinishedIsShownBeforeThePageIsReadAgain() {
        assertEquals(ReportStatus.Ready(v1), reportStatus(FinishState.Ready(v1), null))
        assertEquals(ReportStatus.Ready(v2), reportStatus(FinishState.Ready(v2), v1))
        assertEquals(ReportStatus.Ready(v2), reportStatus(FinishState.Ready(v1), v2))
        assertEquals(ReportStatus.Ready(v1), reportStatus(FinishState.Ready(v1), null, readable = false))
    }

    @Test
    fun progressAppearsOnlyWhenThePagesAreKnown() {
        val rendering = reportStatus(FinishState.Running(FinishStage.RENDERING, 3, 24), v1) as ReportStatus.Generating
        assertEquals(0.125f, rendering.progress)
        assertNull((reportStatus(FinishState.Running(FinishStage.SEALING), null) as ReportStatus.Generating).progress)
    }

    @Test
    fun aFailedNewVersionNeverHidesTheValidOne() {
        ReportFailure.entries.filter { it != ReportFailure.REPORT_ALTERED && it != ReportFailure.CANCELLED }.forEach {
            assertEquals(ReportStatus.Ready(v1, newerFailed = it), reportStatus(FinishState.Failed(it, true), v1))
        }
        assertEquals(ReportStatus.Ready(v1), reportStatus(FinishState.Failed(ReportFailure.CANCELLED, true), v1))
    }

    @Test
    fun withoutAValidPdfTheReasonIsShown() {
        ReportFailure.entries.forEach {
            assertEquals(ReportStatus.Failed(it), reportStatus(FinishState.Failed(it, true), null))
        }
    }

    @Test
    fun anAlteredPdfIsNotOfferedAgain() {
        val altered = ReportStatus.Failed(ReportFailure.REPORT_ALTERED)
        assertEquals(altered, reportStatus(FinishState.Idle, v1, alteredId = "rep_1"))
        assertEquals(altered, reportStatus(FinishState.Failed(ReportFailure.CANCELLED, true), v1, alteredId = "rep_1"))
        assertEquals(altered, reportStatus(FinishState.Failed(ReportFailure.REPORT_ALTERED, true), v1))
        assertEquals(
            ReportStatus.Failed(ReportFailure.NO_SPACE),
            reportStatus(FinishState.Failed(ReportFailure.NO_SPACE, true), v1, alteredId = "rep_1"),
        )
        assertEquals(ReportStatus.Ready(v2), reportStatus(FinishState.Ready(v2), v1, alteredId = "rep_1"))
    }

    @Test
    fun anUnreadableStoreIsNotReportedAsAMissingPdf() {
        assertEquals(ReportStatus.Unavailable, reportStatus(FinishState.Idle, null, readable = false))
        assertEquals(FooterAction.NONE, footerAction(ReportStatus.Unavailable))
    }

    @Test
    fun thePinnedButtonFollowsTheStatus() {
        assertEquals(FooterAction.SHARE, footerAction(ReportStatus.Ready(v1, ReportFailure.NO_SPACE)))
        assertEquals(FooterAction.GENERATE, footerAction(ReportStatus.NotGenerated))
        assertEquals(FooterAction.NONE, footerAction(ReportStatus.Generating(3, 24)))
        assertEquals(FooterAction.GENERATE, footerAction(ReportStatus.Failed(ReportFailure.CANCELLED)))
        assertEquals(FooterAction.GENERATE_AGAIN, footerAction(ReportStatus.Failed(ReportFailure.REPORT_ALTERED)))
        assertEquals(FooterAction.NONE, footerAction(ReportStatus.Failed(ReportFailure.SIGNING_KEY_LOST)))
    }

    @Test
    fun aDraftIsOnlyKeptHereWhileItIsBeingConcluded() {
        assertTrue(isConcluding(FinishState.Running(FinishStage.CHECKING)))
        assertTrue(isConcluding(FinishState.Failed(ReportFailure.NO_SPACE, concluded = true)))
        assertFalse(isConcluding(FinishState.Failed(ReportFailure.NO_SPACE, concluded = false)))
        assertFalse(isConcluding(FinishState.Blocked(emptyList())))
        assertFalse(isConcluding(FinishState.Idle))
    }

    @Test
    fun thePageIsNotReadAgainForEveryPdfPage() {
        val page3 = FinishState.Running(FinishStage.RENDERING, 3, 24)
        assertEquals(readAgainKey(page3), readAgainKey(page3.copy(page = 4)))
        assertNotEquals(readAgainKey(page3), readAgainKey(FinishState.Running(FinishStage.SEALING)))
        assertNotEquals(readAgainKey(page3), readAgainKey(FinishState.Ready(v1)))
    }
}
