package vault.ui.concluded

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.nav.WindowClass
import vault.nav.windowClassFor
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader
import vault.ui.photos.PhotoViewer

// The frozen record, to look at only: photos by Room and the problems with
// the names they had when the Inspection was concluded.
@Composable
fun ConcludedPhotosScreen(container: AppContainer, inspectionId: String) {
    val data = rememberLoader(inspectionId) { concludedRooms(container.session, inspectionId) }
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    val rooms = data.value
    if (rooms == null) {
        ScrollScreen { LoadedContent(data, skeleton = { PhotosSkeleton() }) {} }
        return
    }
    BoxWithConstraints {
        val columns = photoColumns(windowClassFor(maxWidth.value.toInt()))
        ListScreen(state = rememberLazyListState()) {
            item(key = "heading") { ScreenHeading(ConcludedStrings.photosHeading, ConcludedStrings.photosHeadingHelp) }
            if (data.error != null) item(key = "error") { ErrorNotice(data.error, onRetry = data::reload) }
            if (rooms.all { it.photos.isEmpty() }) item(key = "none") { SupportingText(ConcludedStrings.noPhotos) }
            rooms.forEach { room -> roomRecord(container.session, room, columns, onOpen = { viewing = it }) }
        }
    }
    viewing?.let { photoId ->
        PhotoViewer(
            container, inspectionId, rooms.flatMap { room -> room.photos.map { it.id } }, photoId,
            editable = false, onClose = { viewing = null }, onChanged = {},
        )
    }
}

private fun photoColumns(windowClass: WindowClass): Int = when (windowClass) {
    WindowClass.COMPACT -> 2
    WindowClass.MEDIUM -> 3
    WindowClass.EXPANDED -> 4
}

private fun LazyListScope.roomRecord(session: LocalSession, room: ConcludedRoom, columns: Int, onOpen: (String) -> Unit) {
    val key = room.id ?: "loose"
    item(key = "room-$key") { SectionTitle(room.label) }
    if (room.photos.isEmpty()) item(key = "empty-$key") { SupportingText(ConcludedStrings.roomWithoutPhotos) }
    itemsIndexed(room.photos.chunked(columns), key = { _, line -> line.first().id }) { index, line ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            line.forEachIndexed { column, photo ->
                RecordPhoto(session, room, photo, index * columns + column + 1, Modifier.weight(1f)) { onOpen(photo.id) }
            }
            repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (room.problems.isEmpty()) return
    item(key = "problems-$key") {
        RowsCard {
            room.problems.forEachIndexed { index, problem ->
                if (index > 0) RowDivider()
                ActionRow(
                    problem.label, { onOpen(problem.evidenceId) },
                    icon = Icons.Outlined.ReportProblem, supporting = problem.note?.takeIf(String::isNotBlank),
                )
            }
        }
    }
}

@Composable
private fun PhotosSkeleton() = LoadingSkeleton {
    SkeletonLine(0.6f, 24.dp)
    repeat(2) { SkeletonLine(0.3f); SkeletonAction(height = 160.dp) }
}
