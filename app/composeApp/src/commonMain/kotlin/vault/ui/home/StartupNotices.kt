package vault.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.InspectionCard
import vault.local.LocalSession
import vault.local.MissingPhoto
import vault.local.STATUS_SEALED
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.openInspection

// Problems found while opening the app, or left by the full erase. They stay
// until dismissed, since each one asks the user to do, or not to do, something.
@Composable
internal fun StartupNotices(container: AppContainer) {
    val untold by container.startup.untold.collectAsState()
    val news by container.startup.news.collectAsState()
    val report = news?.report
    val action = rememberActionRunner()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        untold?.let { Notice(it, NoticeKind.WARNING, onDismiss = container.startup::dismissUntold) }
        if (report?.migrationError != null) {
            Notice(HomeStrings.importBody, NoticeKind.WARNING, title = HomeStrings.importTitle)
        }
        if (report != null && report.missingPhotos.isNotEmpty()) {
            Notice(
                HomeStrings.missingBody,
                NoticeKind.WARNING,
                title = HomeStrings.missingTitle(report.missingPhotos.size),
                actionLabel = HomeStrings.openInspection,
                onAction = {
                    action.run {
                        val card = withContext(Dispatchers.Default) { container.session.inspectionStillMissing(report.missingPhotos) }
                        // Everything was solved since the app opened.
                        if (card == null) container.startup.dismissNews() else container.navigator.openInspection(card)
                    }
                },
                onDismiss = container.startup::dismissNews,
            )
            ErrorNotice(action.error)
        }
    }
}

// A concluded one cannot be repaired, so a DRAFT comes first.
private suspend fun LocalSession.inspectionStillMissing(photos: List<MissingPhoto>): InspectionCard? =
    stillMissing(photos) { id -> repository.evidencesFor(id).map { it.id } }
        .mapNotNull { cards.card(it) }
        .minByOrNull { it.inspection.status == STATUS_SEALED }

// The notice lists what was missing when the app opened. The user may have
// deleted some of those photos, or their Inspection, since then.
internal suspend fun stillMissing(photos: List<MissingPhoto>, storedPhotos: suspend (inspectionId: String) -> List<String>): List<String> =
    photos.groupBy({ it.inspectionId }, { it.evidenceId }).filter { (inspectionId, missing) ->
        val stored = storedPhotos(inspectionId)
        missing.any { it in stored }
    }.keys.toList()
