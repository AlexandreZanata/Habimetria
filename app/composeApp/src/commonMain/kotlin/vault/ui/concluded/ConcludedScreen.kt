package vault.ui.concluded

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import vault.local.FinishState
import vault.ui.AppContainer
import vault.ui.components.BusyStatus
import vault.ui.components.ErrorNotice
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoader
import vault.ui.inspection.openInspection
import vault.ui.shell.BackInterceptor

internal enum class ConcludedPage { RESULT, DECLARATION, SIGNING }

// The one address of a finished Inspection. It never starts a PDF by
// itself: finishing already did, or the user asks for it here.
@Composable
fun ConcludedScreen(container: AppContainer, inspectionId: String) {
    val state by remember(inspectionId) { container.finishing.state(inspectionId) }.collectAsState()
    val signedCopies by SignedCopyRevision.value.collectAsState()
    val data = rememberLoader(inspectionId, refresh = readAgainKey(state) to signedCopies) { concludedData(container.session, inspectionId) }
    val value = data.value
    when {
        value == null -> ScrollScreen { LoadedContent(data, skeleton = { ConcludedSkeleton() }) {} }
        value.concluded -> ConcludedPages(container, value, state, data.error, data::reload)
        isConcluding(state) -> ScrollScreen {
            ScreenHeading(ConcludedStrings.finishing, ConcludedStrings.finishingBody)
            BusyStatus(ConcludedStrings.finishing)
            ErrorNotice(data.error, onRetry = data::reload)
        }
        // A DRAFT has no result yet, only a next step.
        else -> LaunchedEffect(inspectionId) { container.navigator.openInspection(value.card) }
    }
}

// The longer tasks take the whole screen. Each page keeps what was typed
// and opened in it while the user looks at another one.
@Composable
private fun ConcludedPages(
    container: AppContainer,
    data: ConcludedData,
    state: FinishState,
    loadError: String?,
    reload: () -> Unit,
) {
    var pageName by rememberSaveable { mutableStateOf(ConcludedPage.RESULT.name) }
    var alteredId by rememberSaveable { mutableStateOf<String?>(null) }
    val pages = rememberSaveableStateHolder()
    val status = reportStatus(state, data.reports?.latest, alteredId, readable = data.reports != null)
    val report = (status as? ReportStatus.Ready)?.report
    val page = if (report == null) ConcludedPage.RESULT else ConcludedPage.valueOf(pageName)
    val toResult = { pageName = ConcludedPage.RESULT.name }
    BackInterceptor(container.navigator, enabled = page != ConcludedPage.RESULT) {
        toResult()
        true
    }
    val key = if (page == ConcludedPage.DECLARATION) "$page/${report?.id}" else page.name
    pages.SaveableStateProvider(key) {
        when {
            report != null && page == ConcludedPage.DECLARATION ->
                DeclarationFormPage(container, report, onRegistered = { toResult(); pages.removeState(key) })
            report != null && page == ConcludedPage.SIGNING -> ExternalSigningPage(container, report)
            else -> ResultPage(
                container, data, status, loadError, reload,
                onAltered = { alteredId = it }, onPage = { pageName = it.name },
            )
        }
    }
}

@Composable
private fun ConcludedSkeleton() = LoadingSkeleton {
    SkeletonLine(0.6f, 24.dp)
    SkeletonLine(0.8f)
    SkeletonCard { SkeletonLine(0.5f, 24.dp); SkeletonLine(0.9f) }
    SkeletonAction()
    SkeletonCard { SkeletonLine(0.7f); SkeletonLine(0.6f); SkeletonLine(0.5f) }
}
