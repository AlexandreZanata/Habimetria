package vault.ui.verify

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import vault.ui.components.ActionRow

// A row that opens what is below it. The caller keeps `expanded`, so the
// section stays open after rotation and when the user comes back.
@Composable
internal fun DisclosureRow(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    supporting: String? = null,
) = ActionRow(
    title = title,
    onClick = onToggle,
    modifier = modifier.semantics { stateDescription = if (expanded) VerifyStrings.expanded else VerifyStrings.collapsed },
    icon = icon,
    supporting = supporting,
    trailing = {
        Icon(
            if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    },
)
