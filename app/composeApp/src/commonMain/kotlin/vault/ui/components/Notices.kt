package vault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.Strings
import vault.ui.brand.brand

enum class NoticeKind { INFO, SUCCESS, WARNING, ERROR }

private data class NoticeLook(val icon: ImageVector, val ink: Color, val container: Color)

@Composable
private fun look(kind: NoticeKind): NoticeLook {
    val colors = MaterialTheme.colorScheme
    val brand = MaterialTheme.brand
    return when (kind) {
        NoticeKind.INFO -> NoticeLook(Icons.Outlined.Info, colors.onSurfaceVariant, colors.surfaceVariant)
        NoticeKind.SUCCESS -> NoticeLook(Icons.Filled.CheckCircle, brand.success, brand.successContainer)
        NoticeKind.WARNING -> NoticeLook(Icons.Outlined.WarningAmber, brand.warning, brand.warningContainer)
        NoticeKind.ERROR -> NoticeLook(Icons.Outlined.ErrorOutline, colors.onErrorContainer, colors.errorContainer)
    }
}

// Inline message with an icon, so meaning never depends on color, and
// announced when it appears.
@Composable
fun Notice(
    text: String,
    kind: NoticeKind,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
) {
    val look = look(kind)
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = look.container,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = if (onDismiss == null) 14.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(look.icon, contentDescription = null, tint = look.ink, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (title != null) Text(title, style = MaterialTheme.typography.titleSmall)
                Text(text, style = MaterialTheme.typography.bodyMedium)
                if (actionLabel != null) NoticeAction(actionLabel, onAction)
            }
            if (onDismiss != null) {
                IconButton(onDismiss) { Icon(Icons.Filled.Close, Strings.close, tint = look.ink) }
            }
        }
    }
}

@Composable
fun ErrorNotice(message: String?, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    if (message.isNullOrBlank()) return
    Notice(
        message, NoticeKind.ERROR, modifier,
        actionLabel = if (onRetry != null) Strings.tryAgain else null,
        onAction = { onRetry?.invoke() },
    )
}

// Plain text on the colored ground: a bordered button would weigh more than
// the message it belongs to.
@Composable
private fun NoticeAction(text: String, onClick: () -> Unit) = TextButton(
    onClick, Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(0.dp),
) { Text(text, style = MaterialTheme.typography.titleSmall) }
