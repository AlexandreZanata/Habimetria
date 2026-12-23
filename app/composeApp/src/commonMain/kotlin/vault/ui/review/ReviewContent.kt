package vault.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import vault.local.FinishState
import vault.local.db.LocalEvidence
import vault.local.db.LocalRoom
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.ScreenHeading
import vault.ui.components.ScreenSpacing
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.photos.CaptureFailureNotice
import vault.ui.photos.isFor

@Composable
internal fun ReviewContent(
    container: AppContainer,
    data: ReviewData,
    damaged: List<LocalEvidence>,
    facts: ReviewFacts,
    loadError: String?,
    reload: () -> Unit,
) {
    val id = data.snapshot.inspection.id
    val navigator = container.navigator
    val state = rememberReviewUiState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val action = reviewAction(facts)
    val problem = finishProblem(facts)
    // While the photos are being checked nothing here may change them.
    val enabled = action !is ReviewAction.Working
    // Once per problem: coming back from a Room keeps the list in place.
    var shownProblem by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(problem) {
        val new = problem != null && problem != shownProblem
        shownProblem = problem
        if (new) list.animateScrollToItem(0)
    }
    val openRoom = { room: LocalRoom -> navigator.navigate(Route.Room(id, room.id, room.label)) }
    val openData = { field: String? -> navigator.navigate(Route.ReportData(id, field)) }

    ListScreen(
        state = list,
        footer = {
            // The footer itself explains a photo that can still be saved.
            if (action != ReviewAction.UnsavedPhoto) CaptureFailureNotice(container) { it.isFor(id) }
            ReviewFooter(
                action,
                onPhotos = { navigator.navigate(Route.Rooms(id)) },
                onData = openData,
                onSavePhoto = container.capture::retry,
                onReload = reload,
                onSeeDamaged = { scope.launch { list.animateScrollToItem(0) } },
                onFinish = { state.confirming = true },
            )
        },
    ) {
        item(key = "heading") {
            ScreenHeading(ReviewStrings.title, ReviewStrings.counts(data.photos.size, data.problems.size))
        }
        if (problem != null) {
            item(key = "failure") {
                // What blocks goes away when it is solved; a failure, when read.
                val dismiss = { container.finishing.forget(id) }.takeIf { facts.finish is FinishState.Failed }
                Notice(problem, NoticeKind.ERROR, title = ReviewStrings.finishFailed, onDismiss = dismiss)
            }
        }
        if (loadError != null) item(key = "error") { ErrorNotice(loadError, onRetry = reload) }
        if (damaged.isNotEmpty()) {
            item(key = "damaged") { DamagedPhotos(data, damaged, enabled, openRoom) { state.deletingPhoto = it.id } }
        }
        if (data.snapshot.rooms.isNotEmpty()) item(key = "gaps") { ReviewGaps(data.gaps, enabled, openRoom) }
        data.changes?.let { changes ->
            item(key = "changes") { ReviewChanges(changes, enabled) { navigator.navigate(Route.Compare(id)) } }
        }
        item(key = "data") { ReviewReportData(data.report, data.kind, enabled, openData) }
        item(key = "problems") {
            Column(verticalArrangement = ScreenSpacing) {
                SectionTitle(ReviewStrings.problems)
                if (data.problems.isEmpty()) SupportingText(ReviewStrings.noProblems)
            }
        }
        items(data.problems, key = { it.findingId }) { row ->
            ReviewProblem(
                container.session, row, data.photos.find { it.id == row.evidenceId }, enabled,
                onPhoto = { state.viewingPhoto = row.evidenceId },
                onEdit = { state.editingProblem = row.findingId },
                onRemove = { state.removingProblem = row.findingId },
            )
        }
    }
    ReviewOverlays(container, data, state, canFinish = action == ReviewAction.Finish, enabled = enabled, onChanged = reload)
}
