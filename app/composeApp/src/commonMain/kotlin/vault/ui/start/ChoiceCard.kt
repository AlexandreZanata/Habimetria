package vault.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.components.IconTile
import vault.ui.components.PanelCard
import vault.ui.components.SupportingText

// One answer of a question. Tapping it answers and moves on; `chosen`
// marks the answer given before the user came back.
@Composable
internal fun ChoiceCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    chosen: Boolean = false,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val state = Modifier.semantics {
        role = Role.Button
        if (chosen) selected = true
    }
    PanelCard(modifier.then(state), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke(this)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (supporting != null) SupportingText(supporting)
            }
            if (chosen) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun ChoiceCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    supporting: String? = null,
    chosen: Boolean = false,
) = ChoiceCard(title, onClick, supporting = supporting, chosen = chosen, leading = { IconTile(icon) })
