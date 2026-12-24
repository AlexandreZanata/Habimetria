package vault.ui.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.LoadingSkeleton
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.start.InspectionEdits

// Report data of a DRAFT, stored as it is typed. `field` opens the form at
// one place, by its key.
@Composable
fun ReportDataScreen(container: AppContainer, inspectionId: String, field: String?) {
    // The step 1 sheet opens over this screen and can change the kind.
    val data = rememberLoader(inspectionId, refresh = InspectionEdits.revision) { openReport(container, inspectionId) }
    when (val opening = data.value) {
        null -> LoadingForm(data.error, data::reload)
        ReportOpening.Concluded -> LaunchedEffect(Unit) { container.navigator.navigate(Route.Concluded(inspectionId)) }
        ReportOpening.Unreadable -> ScrollScreen {
            ScreenHeading(ReportDataStrings.title)
            Notice(ReportDataStrings.unreadable, NoticeKind.ERROR)
        }
        is ReportOpening.Editing -> ReportFormScreen(container, opening.form, field)
    }
}

@Composable
internal fun LoadingForm(error: String?, onRetry: () -> Unit) {
    val loading = rememberLoadingVisible(error == null)
    ScrollScreen {
        ErrorNotice(error, onRetry = onRetry)
        if (loading) {
            LoadingSkeleton {
                SkeletonLine(0.6f)
                SkeletonLine(0.9f)
                repeat(2) { SkeletonCard { repeat(3) { SkeletonAction() } } }
            }
        }
    }
}
