package vault.ui.review

import vault.local.FinishStage
import vault.local.FinishState
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.SEAL_PACKAGE_SIZE
import vault.local.SEAL_TOO_MANY_PHOTOS
import vault.ui.capture.CaptureState
import vault.ui.photos.isFor

// What the pinned button of Review knows. `limits` holds the size reasons
// of the quick assessment.
internal data class ReviewFacts(
    val photos: Int,
    val finish: FinishState = FinishState.Idle,
    val takingPhoto: Boolean = false,
    val unsavedPhoto: Boolean = false,
    val reportStored: Boolean = true,
    val issues: List<ReportIssue> = emptyList(),
    val damagedPhotos: Int = 0,
    val limits: List<String> = emptyList(),
)

internal sealed interface ReviewAction {
    data class Working(val stage: FinishStage) : ReviewAction
    data object SavingPhoto : ReviewAction
    data object UnsavedPhoto : ReviewAction
    data object NoPhotos : ReviewAction
    data object UnsavedData : ReviewAction

    // The stored record cannot be read, so no field can be offered.
    data object BrokenData : ReviewAction
    data class CompleteData(val count: Int, val first: ReportField) : ReviewAction
    data class DamagedPhotos(val count: Int) : ReviewAction
    data object TooManyPhotos : ReviewAction
    data object TooLarge : ReviewAction
    data object Finish : ReviewAction
}

// One action at a time, the first that stands in the way. Gaps are not
// here: they warn and never block.
internal fun reviewAction(facts: ReviewFacts): ReviewAction = when {
    facts.finish is FinishState.Running -> ReviewAction.Working(facts.finish.stage)
    facts.takingPhoto -> ReviewAction.SavingPhoto
    facts.unsavedPhoto -> ReviewAction.UnsavedPhoto
    facts.photos == 0 -> ReviewAction.NoPhotos
    !facts.reportStored -> ReviewAction.UnsavedData
    facts.issues.any { it.field == ReportField.PROFILE } -> ReviewAction.BrokenData
    facts.issues.isNotEmpty() -> ReviewAction.CompleteData(facts.issues.size, facts.issues.first().field)
    facts.damagedPhotos > 0 -> ReviewAction.DamagedPhotos(facts.damagedPhotos)
    SEAL_TOO_MANY_PHOTOS in facts.limits -> ReviewAction.TooManyPhotos
    SEAL_PACKAGE_SIZE in facts.limits -> ReviewAction.TooLarge
    else -> ReviewAction.Finish
}

// The PDF belongs to the concluded screen, whether it worked or not.
internal fun FinishState.isConcluded(): Boolean = when (this) {
    FinishState.Idle, is FinishState.Blocked -> false
    is FinishState.Running -> stage == FinishStage.RENDERING
    is FinishState.Ready -> true
    is FinishState.Failed -> concluded
}

// Any photo being taken stops finishing: it may still belong here.
internal fun CaptureState.isTaking(): Boolean = this is CaptureState.Taking

// A photo of this Inspection that is on disk but not in it yet. After
// finishing it could never be added.
internal fun CaptureState.hasUnsavedPhoto(inspectionId: String): Boolean =
    this is CaptureState.Failed && unsaved?.isFor(inspectionId) == true
