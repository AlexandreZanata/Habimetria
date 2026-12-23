package vault.ui.property

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import vault.local.STATUS_SEALED
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.LoadingSkeleton
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.RowsCard
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.inspection.DeleteInspectionDialog
import vault.ui.inspection.StartExitDialog
import vault.ui.inspection.openInspection
import vault.ui.shell.LocalMessenger

// Everything about one address: its history by rental, what to do next,
// and what was noticed after each Inspection.
@Composable
fun PropertyDetailScreen(container: AppContainer, propertyId: String) {
    val cover by CoverRevision.value.collectAsState()
    val data = rememberLoader(propertyId, refresh = cover) { loadPropertyDetails(container.session, propertyId) }
    val value = data.value
    if (value == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            if (loading) PropertySkeleton()
        }
        return
    }
    var exitOf by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val timeline = value.timeline
    val archived = value.property.archived
    val next = nextPropertyAction(timeline, archived)
    val messenger = LocalMessenger.current
    val startInspection = { container.navigator.navigate(Route.NewInspection(propertyId)) }
    val restore: suspend () -> Unit = {
        container.session.restoreProperty(propertyId)
        messenger.show(PropertyStrings.restoredDone)
        data.reload()
    }

    ScrollScreen(footer = { NextActionButton(container, next, startInspection, onExit = { exitOf = it.id }, onRestore = restore) }) {
        ErrorNotice(data.error, onRetry = data::reload)
        PropertyHeader(container, value.property)
        if (archived) Notice(PropertyStrings.archivedNote, NoticeKind.INFO, title = PropertyStrings.archivedTitle)
        TimelineView(
            timeline, archived,
            TimelineActions(
                onOpen = container.navigator::openInspection,
                onDelete = { deleting = it.inspection.id },
                onExit = { exitOf = it.id },
                onCompare = { container.navigator.navigate(Route.Compare(it)) },
            ),
        )
        if (next is PropertyAction.StartExit) SecondaryButton(TimelineStrings.newRental, startInspection)
        val problems = value.removal.occurrenceCount
        if (problems > 0 || timeline.inspections.any { it.inspection.status == STATUS_SEALED }) {
            RowsCard {
                ActionRow(
                    TimelineStrings.problems,
                    { container.navigator.navigate(Route.Occurrences(propertyId)) },
                    icon = Icons.Outlined.ReportProblem,
                    supporting = if (problems == 0) TimelineStrings.noProblems else TimelineStrings.problemCount(problems),
                )
            }
        }
        PropertyOptions(container, value, restore, onChanged = data::reload)
    }

    val rental = timeline.rentals.firstOrNull { it.id == exitOf }
    if (rental != null && rental.awaitsExit) {
        StartExitDialog(container, rental.id, rental.entry?.concludedOn(), onDismiss = { exitOf = null })
    }
    timeline.inspections.firstOrNull { it.inspection.id == deleting }?.let { card ->
        DeleteInspectionDialog(container, card, onDismiss = { deleting = null }, onDeleted = data::reload)
    }
}

@Composable
private fun PropertySkeleton() = LoadingSkeleton {
    SkeletonAction(height = 168.dp)
    SkeletonLine(0.7f, 24.dp)
    SkeletonCard { SkeletonLine(0.5f); SkeletonLine(0.8f); SkeletonLine(0.5f); SkeletonLine(0.8f) }
}
