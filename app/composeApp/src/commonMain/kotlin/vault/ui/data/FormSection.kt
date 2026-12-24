package vault.ui.data

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.components.ActionRow
import vault.ui.components.RowsCard

// A card that opens and closes. `complete` is null for a group that has
// nothing to complete.
@Composable
internal fun FormSection(
    title: String,
    status: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    complete: Boolean? = null,
    content: @Composable ColumnScope.() -> Unit,
) = RowsCard {
    ActionRow(
        title = title,
        onClick = onToggle,
        modifier = Modifier.stateText(if (expanded) ReportDataStrings.opened else ReportDataStrings.closed).semantics { heading() },
        icon = when (complete) {
            null -> null
            true -> Icons.Filled.CheckCircle
            false -> Icons.Outlined.RadioButtonUnchecked
        },
        supporting = status,
        trailing = {
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
    if (expanded) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}
