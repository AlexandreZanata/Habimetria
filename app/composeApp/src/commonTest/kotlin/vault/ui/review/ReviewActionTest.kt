package vault.ui.review

import vault.local.CaptureTarget
import vault.local.FinishStage
import vault.local.FinishState
import vault.local.ReportFailure
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind
import vault.local.SEAL_PACKAGE_SIZE
import vault.local.SEAL_REPORT_DETAILS
import vault.local.SEAL_TOO_MANY_PHOTOS
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewActionTest {
    private val name = ReportIssue(ReportField.AUTHOR_NAME, ReportIssueKind.MISSING)
    private val scope = ReportIssue(ReportField.SCOPE, ReportIssueKind.MISSING)
    private val broken = ReportIssue(ReportField.PROFILE, ReportIssueKind.INVALID)

    // From the most to the least urgent: each one alone, in button order.
    private val obstacles = listOf<Pair<(ReviewFacts) -> ReviewFacts, ReviewAction>>(
        { f: ReviewFacts -> f.copy(finish = FinishState.Running(FinishStage.CHECKING)) } to ReviewAction.Working(FinishStage.CHECKING),
        { f: ReviewFacts -> f.copy(takingPhoto = true) } to ReviewAction.SavingPhoto,
        { f: ReviewFacts -> f.copy(unsavedPhoto = true) } to ReviewAction.UnsavedPhoto,
        { f: ReviewFacts -> f.copy(photos = 0) } to ReviewAction.NoPhotos,
        { f: ReviewFacts -> f.copy(reportStored = false) } to ReviewAction.UnsavedData,
        { f: ReviewFacts -> f.copy(issues = listOf(broken) + f.issues) } to ReviewAction.BrokenData,
        { f: ReviewFacts -> f.copy(issues = f.issues + name + scope) } to ReviewAction.CompleteData(2, ReportField.AUTHOR_NAME),
        { f: ReviewFacts -> f.copy(damagedPhotos = 3) } to ReviewAction.DamagedPhotos(3),
        { f: ReviewFacts -> f.copy(limits = f.limits + SEAL_TOO_MANY_PHOTOS) } to ReviewAction.TooManyPhotos,
        { f: ReviewFacts -> f.copy(limits = f.limits + SEAL_PACKAGE_SIZE) } to ReviewAction.TooLarge,
    )

    @Test
    fun everyCombinationShowsTheMostUrgentObstacle() {
        for (mask in 0 until (1 shl obstacles.size)) {
            val present = obstacles.filterIndexed { index, _ -> mask and (1 shl index) != 0 }
            val facts = present.fold(ReviewFacts(photos = 12)) { facts, (apply, _) -> apply(facts) }
            assertEquals(present.firstOrNull()?.second ?: ReviewAction.Finish, reviewAction(facts), "mask $mask")
        }
    }

    @Test
    fun failedOrBlockedAttemptCanBeRepeated() {
        val again = listOf(
            FinishState.Idle, FinishState.Failed(ReportFailure.NO_SPACE, concluded = false),
            FinishState.Blocked(listOf(SEAL_REPORT_DETAILS)),
        )
        again.forEach { assertEquals(ReviewAction.Finish, reviewAction(ReviewFacts(photos = 1, finish = it))) }
    }

    @Test
    fun concludedScreenTakesOverOnceSealed() {
        assertFalse(FinishState.Idle.isConcluded())
        assertFalse(FinishState.Running(FinishStage.CHECKING).isConcluded())
        assertFalse(FinishState.Running(FinishStage.SEALING).isConcluded())
        assertTrue(FinishState.Running(FinishStage.RENDERING).isConcluded())
        assertTrue(FinishState.Failed(ReportFailure.NO_SPACE, concluded = true).isConcluded())
        assertFalse(FinishState.Failed(ReportFailure.NO_SPACE, concluded = false).isConcluded())
        assertFalse(FinishState.Blocked(emptyList()).isConcluded())
    }

    @Test
    fun onlyAPhotoOfThisInspectionThatCanStillBeSavedWaits() {
        fun failed(owner: String, canRetry: Boolean) = CaptureRequest(CaptureTarget.INSPECTION, owner).let {
            CaptureState.Failed(it, "x", unsaved = it.takeIf { canRetry })
        }
        assertTrue(failed("insp", canRetry = true).hasUnsavedPhoto("insp"))
        assertFalse(failed("insp", canRetry = false).hasUnsavedPhoto("insp"))
        assertFalse(failed("other", canRetry = true).hasUnsavedPhoto("insp"))
        assertFalse(CaptureState.Idle.hasUnsavedPhoto("insp"))
        assertTrue(CaptureState.Taking(CaptureRequest(CaptureTarget.INSPECTION, "other")).isTaking())
    }
}
