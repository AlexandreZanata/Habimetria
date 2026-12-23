package vault.ui.start

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.db.LocalProperty
import vault.ui.components.ActionRow
import vault.ui.components.RowsCard
import vault.ui.property.PropertyCover

@Composable
internal fun PropertyChoiceCard(session: LocalSession, property: LocalProperty, chosen: Boolean, onClick: () -> Unit) = ChoiceCard(
    title = property.displayName,
    onClick = onClick,
    supporting = property.addressBelowName,
    chosen = chosen,
    leading = { PropertyCover(session, property, Modifier.size(56.dp).clip(MaterialTheme.shapes.small)) },
)

// Which Property the question is about, once that is already decided.
@Composable
internal fun PropertyInQuestion(name: String, address: String? = null) = RowsCard {
    ActionRow(name, onClick = null, icon = Icons.Outlined.HomeWork, supporting = address)
}
