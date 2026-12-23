package vault.ui.compare

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.PositionPair
import vault.nav.useSideBySide
import vault.nav.windowClassFor
import vault.ui.AppContainer
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader

private class CompareData(val tenancyId: String?, val linked: Boolean, val pairs: List<PositionPair>)

private suspend fun compareData(session: LocalSession, exitId: String): CompareData {
    val exit = session.repository.getInspection(exitId) ?: throw LocalValidationException("inspection not found")
    if (!session.compare.hasLinkedEntry(exitId)) return CompareData(exit.tenancyId, linked = false, emptyList())
    return CompareData(exit.tenancyId, linked = true, comparable(session.compare.pairsForExit(exitId)))
}

// Same Room, same shot, entry and exit. Nothing here changes a concluded
// Inspection or its PDF.
@Composable
fun CompareScreen(container: AppContainer, exitInspectionId: String) {
    val data = rememberLoader(exitInspectionId) { compareData(container.session, exitInspectionId) }
    val value = data.value
    when {
        value == null -> ScrollScreen { LoadedContent(data, skeleton = { CompareSkeleton() }) {} }
        value.pairs.isEmpty() -> ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            ScreenHeading(CompareStrings.heading, if (value.linked) CompareStrings.noPairs else CompareStrings.notLinked)
        }
        else -> ComparePairsList(container.session, value, data.error, data::reload)
    }
}

@Composable
private fun ComparePairsList(session: LocalSession, data: CompareData, loadError: String?, reload: () -> Unit) {
    var filterName by rememberSaveable { mutableStateOf(CompareFilter.ALL.name) }
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    var viewed by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val filter = CompareFilter.valueOf(filterName)
    val shown = filtered(data.pairs, filter)
    BoxWithConstraints {
        val columns = if (useSideBySide(windowClassFor(maxWidth.value.toInt()))) 2 else 1
        ListScreen(state = rememberLazyListState()) {
            item(key = "heading") { ScreenHeading(CompareStrings.heading) }
            if (loadError != null) item(key = "error") { ErrorNotice(loadError, onRetry = reload) }
            item(key = "notice") { Notice(CompareStrings.notice, NoticeKind.INFO) }
            item(key = "filter") {
                ChipGroup {
                    ChoiceChip(CompareStrings.all(data.pairs.size), filter == CompareFilter.ALL, { filterName = CompareFilter.ALL.name })
                    ChoiceChip(
                        CompareStrings.changed(data.pairs.count { it.differs }), filter == CompareFilter.CHANGED,
                        { filterName = CompareFilter.CHANGED.name },
                    )
                }
            }
            if (shown.isEmpty()) item(key = "none") { SupportingText(CompareStrings.noChanges) }
            byRoom(shown).forEach { room ->
                roomPairs(session, room, columns) { key ->
                    viewed = shown.map { it.key }
                    viewing = key
                }
            }
        }
    }
    viewing?.let { current ->
        val byKey = data.pairs.associateBy { it.key }
        CompareViewer(
            session, data.tenancyId, viewed.mapNotNull(byKey::get), current,
            onMove = { viewing = it }, onClose = { viewing = null }, onChanged = reload,
        )
    }
}

private fun LazyListScope.roomPairs(session: LocalSession, room: RoomPairs, columns: Int, onOpen: (String) -> Unit) {
    item(key = "room-${room.roomId}") { SectionTitle(room.label) }
    items(room.pairs.chunked(columns), key = { it.first().key }) { line ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            line.forEach { pair -> PairCard(session, pair, { onOpen(pair.key) }, Modifier.weight(1f)) }
            repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun CompareSkeleton() = LoadingSkeleton {
    SkeletonLine(0.7f, 24.dp)
    repeat(2) { SkeletonCard { SkeletonLine(0.4f); SkeletonAction(height = 140.dp) } }
}
