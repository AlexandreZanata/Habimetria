package vault.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal class GoogleColors(val ground: Color, val border: Color, val text: Color)

// Fixed by Google's brand rules, in both appearances.
internal val GoogleLight = GoogleColors(Color(0xFFFFFFFF), Color(0xFF747775), Color(0xFF1F1F1F))
internal val GoogleDark = GoogleColors(Color(0xFF131314), Color(0xFF8E918F), Color(0xFFE3E3E3))

// The one button that does not use the app's style: its colors, font, mark
// and spaces belong to Google, so nothing here comes from the theme.
private val GoogleText = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
private const val DISABLED_ALPHA = 0.38f

// The label names the action for a screen reader too; the mark only repeats it.
@Composable
internal fun GoogleButton(text: String, onClick: () -> Unit, enabled: Boolean) {
    val colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) GoogleDark else GoogleLight
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.extraSmall,
        color = colors.ground,
        contentColor = colors.text,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else DISABLED_ALPHA).semantics { role = Role.Button },
    ) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(GoogleMark, contentDescription = null, Modifier.size(20.dp))
            Text(text, style = GoogleText)
        }
    }
}
