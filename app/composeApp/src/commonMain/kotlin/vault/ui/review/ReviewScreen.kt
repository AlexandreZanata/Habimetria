package vault.ui.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import vault.local.FinishState
import vault.local.STATUS_DRAFT
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.LoadingSkeleton
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.start.InspectionEdits

// Step 3: what is missing, what was recorded and what will be printed.
// Finishing runs in the process, so this screen only follows it.
@Composable
fun ReviewScreen(container: AppContainer, inspectionId: String) {
    val session = container.session
    val capture by container.capture.state.collectAsState()
    val finish by remember(inspectionId) { container.finishing.state(inspectionId) }.collectAsState()
    // A photo just saved, or a change made in the step 1 sheet.
    val data = rememberLoader(inspectionId, refresh = capture to InspectionEdits.revision) { session.reviewData(inspectionId) }
    // Apart from the rest: it opens the key store, which may fail, and
    // finishing repeats every check anyway.
    val assessment = rememberLoader(inspectionId, refresh = data.value) { session.sealer.quickAssess(inspectionId) }
    val value = data.value
    val concluded = finish.isConcluded() || (value != null && value.snapshot.inspection.status != STATUS_DRAFT)
    LaunchedEffect(concluded) { if (concluded) container.navigator.navigate(Route.Concluded(inspectionId)) }

    if (value == null) {
        ReviewLoading(data.error, data::reload)
    } else if (!concluded) {
        val blocked = (finish as? FinishState.Blocked)?.eligibility
        val refused = value.lostFiles + assessment.value?.unreadable.orEmpty() + blocked?.unreadable.orEmpty()
        val damaged = remember(value, refused) { value.photos.filter { it.id in refused || !value.hasRoom(it) } }
        val facts = ReviewFacts(
            photos = value.photos.size,
            finish = finish,
            takingPhoto = capture.isTaking(),
            unsavedPhoto = capture.hasUnsavedPhoto(inspectionId),
            reportStored = value.report.stored,
            issues = value.report.issues,
            damagedPhotos = damaged.size,
            limits = assessment.value?.reasons.orEmpty(),
        )
        ReviewContent(container, value, damaged, facts, data.error, data::reload)
    }
}

@Composable
private fun ReviewLoading(error: String?, onRetry: () -> Unit) {
    val visible = rememberLoadingVisible(error == null)
    ListScreen {
        item { ErrorNotice(error, onRetry = onRetry) }
        if (visible) {
            item {
                LoadingSkeleton {
                    SkeletonLine(0.7f)
                    repeat(3) {
                        SkeletonCard {
                            SkeletonLine(0.5f)
                            SkeletonAction()
                        }
                    }
                }
            }
        }
    }
}
