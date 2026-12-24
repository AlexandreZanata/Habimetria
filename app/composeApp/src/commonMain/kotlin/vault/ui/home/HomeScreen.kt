package vault.ui.home

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import vault.local.InspectionCard
import vault.local.STATUS_DRAFT
import vault.local.STATUS_SEALED
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.LoadingSkeleton
import vault.ui.components.PrimaryButton
import vault.ui.components.SearchField
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonAction
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.inspection.InspectionCardView

private const val PAGE = 50
private const val SEARCH_FROM = 8
private const val TYPING_PAUSE_MS = 250L

private class HomeData(val drafts: List<InspectionCard>, val concluded: List<InspectionCard>, val filtered: Boolean) {
    val isEmpty get() = drafts.isEmpty() && concluded.isEmpty()
}

// Start of the app: what is unfinished first, then the results. One
// pinned action starts something new.
@Composable
fun HomeScreen(container: AppContainer) {
    var query by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    var shown by rememberSaveable { mutableIntStateOf(PAGE) }
    var searchable by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(query) {
        if (query != applied) delay(TYPING_PAUSE_MS)
        applied = query
    }
    val data = rememberLoader(refresh = applied to shown) {
        val cards = container.session.cards
        HomeData(
            drafts = cards.cards(STATUS_DRAFT, applied, limit = shown),
            concluded = cards.cards(STATUS_SEALED, applied, limit = shown),
            filtered = applied.isNotBlank(),
        )
    }
    val value = data.value
    LaunchedEffect(value) {
        if (value != null && !value.filtered) searchable = value.drafts.size + value.concluded.size > SEARCH_FROM
    }
    val start = { container.navigator.navigate(Route.NewInspection()) }
    if (value == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ListScreen(footer = { NewInspectionButton(start) }) {
            item { ErrorNotice(data.error, onRetry = data::reload) }
            if (loading) item { HomeSkeleton() }
        }
        return
    }
    // The saved scroll position is only restored once there are rows.
    val list = rememberLazyListState()
    val untold by container.startup.untold.collectAsState()
    // The full erase ends here, and what it left to do is at the top.
    LaunchedEffect(untold) { if (untold != null) list.scrollToItem(0) }
    ListScreen(state = list, footer = { NewInspectionButton(start) }) {
        item(key = "news") { StartupNotices(container) }
        if (data.error != null) item(key = "error") { ErrorNotice(data.error, onRetry = data::reload) }
        if (value.isEmpty && !value.filtered) item(key = "first") { FirstInspection() }
        if (searchable) item(key = "search") { SearchField(query, onChange = { query = it }, HomeStrings.search, HomeStrings.clearSearch) }
        if (value.isEmpty && value.filtered) item(key = "none") { SupportingText(HomeStrings.noResults) }
        section(HomeStrings.drafts, value.drafts, container, data::reload)
        section(HomeStrings.concluded, value.concluded, container, data::reload)
        if (maxOf(value.drafts.size, value.concluded.size) >= shown) {
            item(key = "more") { SecondaryButton(HomeStrings.showMore, { shown += PAGE }) }
        }
    }
}

@Composable
private fun NewInspectionButton(onClick: () -> Unit) = PrimaryButton(Strings.newInspection, onClick, icon = Icons.Filled.Add)

private fun LazyListScope.section(title: String, cards: List<InspectionCard>, container: AppContainer, onChanged: () -> Unit) {
    if (cards.isEmpty()) return
    item(key = title) { SectionTitle(title) }
    items(cards, key = { it.inspection.id }) { InspectionCardView(container, it, onChanged) }
}

@Composable
private fun HomeSkeleton() = LoadingSkeleton {
    repeat(3) { SkeletonCard { SkeletonLine(0.7f); SkeletonLine(0.45f); SkeletonAction() } }
}
