package vault.ui.property

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.SearchField
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.start.filterProperties

private const val SEARCH_FROM = 8

// Every address and what exists for it. A Property is registered by its
// first Inspection, so the only thing to start here is an Inspection.
@Composable
fun PropertyListScreen(container: AppContainer) {
    var query by rememberSaveable { mutableStateOf("") }
    var archivedChosen by rememberSaveable { mutableStateOf(false) }
    val data = rememberLoader { loadPropertyRows(container.session) }
    val rows = data.value
    val start = { container.navigator.navigate(Route.NewInspection()) }
    if (rows == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ListScreen(footer = { NewInspectionButton(start) }) {
            item { ErrorNotice(data.error, onRetry = data::reload) }
            if (loading) item { PropertyListSkeleton() }
        }
        return
    }
    val (archived, active) = remember(rows) { rows.partition { it.property.archived } }
    val showArchived = archivedChosen && archived.isNotEmpty()
    val chosen = if (showArchived) archived else active
    val searchable = chosen.size > SEARCH_FROM
    val shown = remember(chosen, query) {
        if (!searchable) return@remember chosen
        val found = filterProperties(chosen.map { it.property }, query).mapTo(HashSet()) { it.id }
        chosen.filter { it.property.id in found }
    }
    ListScreen(state = rememberLazyListState(), footer = { NewInspectionButton(start) }) {
        if (data.error != null) item(key = "error") { ErrorNotice(data.error, onRetry = data::reload) }
        if (archived.isNotEmpty()) item(key = "filter") { VisibilityFilter(showArchived, onChange = { archivedChosen = it }) }
        if (searchable) item(key = "search") { SearchField(query, onChange = { query = it }, PropertyStrings.search, PropertyStrings.clearSearch) }
        when {
            rows.isEmpty() -> item(key = "first") { FirstProperty() }
            chosen.isEmpty() -> item(key = "archived") { SupportingText(PropertyStrings.allArchived) }
            shown.isEmpty() -> item(key = "none") { SupportingText(PropertyStrings.noResults) }
        }
        items(shown, key = { it.property.id }) { row ->
            PropertyCard(container.session, row, onOpen = { container.navigator.navigate(Route.PropertyDetail(row.property.id)) })
        }
    }
}

@Composable
private fun NewInspectionButton(onClick: () -> Unit) = PrimaryButton(Strings.newInspection, onClick, icon = Icons.Filled.Add)

@Composable
private fun VisibilityFilter(archived: Boolean, onChange: (Boolean) -> Unit) = ChipGroup {
    ChoiceChip(PropertyStrings.active, selected = !archived, onClick = { onChange(false) })
    ChoiceChip(PropertyStrings.archivedFilter, selected = archived, onClick = { onChange(true) })
}

@Composable
private fun FirstProperty() = PanelCard {
    SectionTitle(PropertyStrings.emptyTitle)
    BodyText(PropertyStrings.emptyBody)
}
