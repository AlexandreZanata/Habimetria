package vault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vault.ui.brand.brand

// The card used everywhere: warm surface, fine outline, no shadow.
@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val border = BorderStroke(1.dp, colors.outlineVariant)
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
    if (onClick == null) {
        Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.large, colors.surface, border = border, content = body)
    } else {
        Surface(onClick, modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surface, border = border, content = body)
    }
}

// Card whose children are full-width rows separated by RowDivider.
@Composable
fun RowsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Column(content = content) }
}

@Composable
fun RowDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

// One tappable line. A chevron means it opens another screen; pass
// `trailing` when the row does something else.
@Composable
fun ActionRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    supporting: String? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (destructive) colors.error else colors.onSurface
    val tap = if (onClick == null) Modifier else Modifier.clickable(enabled, role = Role.Button, onClick = onClick)
    Row(
        modifier.fillMaxWidth().then(tap).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val alpha = if (enabled) 1f else 0.5f
        if (icon != null) {
            Icon(
                icon, contentDescription = null, modifier = Modifier.size(22.dp),
                tint = (if (destructive) colors.error else colors.primary).copy(alpha = alpha),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = ink.copy(alpha = alpha), style = MaterialTheme.typography.titleSmall)
            if (supporting != null) {
                Text(supporting, color = colors.onSurfaceVariant.copy(alpha = alpha), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null && !destructive) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

// Decorative icon square that opens a card.
@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.small, color = MaterialTheme.brand.mark, contentColor = MaterialTheme.brand.onMark) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(10.dp).size(22.dp))
    }
}
