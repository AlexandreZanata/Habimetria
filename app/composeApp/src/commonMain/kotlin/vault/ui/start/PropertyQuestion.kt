package vault.ui.start

import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.LocalSession
import vault.local.db.LocalProperty
import vault.ui.components.ListScreen
import vault.ui.components.ScreenHeading
import vault.ui.components.SearchField
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

private const val SEARCH_FROM = 8

// Properties already on this phone, newest first. A new address is always
// one tap away, however long the list is.
@Composable
internal fun PropertyQuestion(
    session: LocalSession,
    properties: List<LocalProperty>,
    chosen: String?,
    onChoose: (String) -> Unit,
    onOther: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(properties, query) { filterProperties(properties, query) }
    ListScreen(footer = { SecondaryButton(StartStrings.otherAddress, onOther, icon = Icons.Filled.Add) }) {
        item(key = "heading") { ScreenHeading(StartStrings.propertyTitle) }
        if (properties.size > SEARCH_FROM) {
            item(key = "search") {
                SearchField(query, onChange = { query = it }, StartStrings.propertySearch, StartStrings.clearSearch)
            }
        }
        if (shown.isEmpty()) item(key = "none") { SupportingText(StartStrings.noPropertyFound) }
        items(shown, key = { it.id }) { property ->
            PropertyChoiceCard(session, property, chosen = property.id == chosen, onClick = { onChoose(property.id) })
        }
    }
}
