package vault.ui.property

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import vault.local.CaptureTarget
import vault.local.OccurrenceRow
import vault.ui.AppContainer
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.LoadingSkeleton
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.ScrollScreen
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.photos.rememberPhotoTaker
import vault.ui.shell.BackInterceptor
import vault.ui.shell.LocalMessenger

private class Occurrences(val rows: List<OccurrenceRow>, val draft: OccurrenceDraft)

// Problems noticed after an Inspection. They belong to the Property and
// never touch what was concluded. Opened from a concluded page
// (`inspectionId`), it starts in the form, and Back returns there.
@Composable
fun OccurrencesScreen(container: AppContainer, propertyId: String, inspectionId: String?) {
    val capture by container.capture.state.collectAsState()
    val saved = (capture as? CaptureState.Saved)?.takeIf { it.request.target == CaptureTarget.OCCURRENCE }?.photoId
    val data = rememberLoader(propertyId, refresh = saved) {
        Occurrences(container.session.occurrenceRows.forProperty(propertyId), container.occurrenceDrafts().load(propertyId))
    }
    val value = data.value
    if (value == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            if (loading) LoadingSkeleton { repeat(2) { SkeletonCard { SkeletonLine(0.7f); SkeletonLine(0.4f) } } }
        }
        return
    }
    val messenger = LocalMessenger.current
    val camera = rememberPhotoTaker(container)
    val saving = rememberActionRunner()
    var draft by rememberOccurrenceDraft(container, propertyId, value.draft)
    var writing by rememberSaveable { mutableStateOf(inspectionId != null) }
    var openedHere by rememberSaveable { mutableStateOf(false) }
    val photograph = { id: String -> camera.take(CaptureRequest(CaptureTarget.OCCURRENCE, id)) }
    LaunchedEffect(saved) {
        if (saved != null) {
            messenger.show(OccurrenceStrings.photoSaved)
            container.capture.acknowledge()
        }
    }
    BackInterceptor(container.navigator, enabled = writing && openedHere) {
        writing = false
        true
    }

    if (writing) {
        OccurrenceForm(
            draft, saving, onChange = { draft = it },
            onSave = { withPhoto ->
                saving.run {
                    // Leaving now must not keep the text of a problem that was
                    // recorded: saving it again would make a second copy.
                    val created = withContext(NonCancellable + Dispatchers.Default) {
                        container.session.occurrences.createOccurrence(propertyId, draft.title, draft.details).also {
                            draft = OccurrenceDraft()
                            container.occurrenceDrafts().keep(propertyId, OccurrenceDraft())
                        }
                    }
                    writing = false
                    data.reload()
                    messenger.show(OccurrenceStrings.saved)
                    if (withPhoto) photograph(created.id)
                }
            },
        )
    } else {
        OccurrenceList(
            container, value.rows, data.error, data::reload,
            newLabel = if (draft.isBlank) OccurrenceStrings.new else OccurrenceStrings.resume,
            photoBusy = camera.busy,
            onNew = {
                writing = true
                openedHere = true
            },
            onPhotograph = photograph,
        )
    }
}

@Composable
private fun OccurrenceList(
    container: AppContainer,
    rows: List<OccurrenceRow>,
    error: String?,
    onRetry: () -> Unit,
    newLabel: String,
    photoBusy: Boolean,
    onNew: () -> Unit,
    onPhotograph: (String) -> Unit,
) {
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    ListScreen(state = rememberLazyListState(), footer = { PrimaryButton(newLabel, onNew, icon = Icons.Filled.Add) }) {
        if (error != null) item(key = "error") { ErrorNotice(error, onRetry = onRetry) }
        item(key = "body") { SupportingText(OccurrenceStrings.listBody) }
        if (rows.isEmpty()) item(key = "empty") { PanelCard { SupportingText(OccurrenceStrings.empty) } }
        items(rows, key = { it.id }) { row ->
            OccurrenceCard(
                container, row, photoBusy,
                onPhotograph = { onPhotograph(row.id) },
                onDelete = { deleting = row.id },
                onView = { viewing = it },
            )
        }
    }
    rows.firstOrNull { row -> row.attachments.any { it.id == viewing } }?.let { row ->
        OccurrencePhotoViewer(container.session, row, viewing.orEmpty(), onShow = { viewing = it }, onDismiss = { viewing = null })
    }
    rows.firstOrNull { it.id == deleting }?.let { row ->
        DeleteOccurrenceDialog(container, row, onDismiss = { deleting = null }, onDeleted = onRetry)
    }
}
