package vault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vault.ui.brand.brand

// Side by side, two labels need every point of their half: ButtonPair.kt.
private val LabelPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp)
private val ButtonHeight = 52.dp

// The one filled button of a screen. Its label names what happens next.
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    colors: ButtonColors = actionButtonColors(),
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shape = MaterialTheme.shapes.medium,
        contentPadding = LabelPadding,
        modifier = modifier.fillMaxWidth().heightIn(min = ButtonHeight),
    ) { ButtonLabel(text, icon) }
}

// Every other action. The light ground and the thin border keep it a button
// on a page, on a card and in a dialog alike.
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = LabelPadding,
        colors = outlinedColors(if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
        border = outlinedBorder(enabled),
        modifier = modifier.fillMaxWidth().heightIn(min = ButtonHeight),
    ) { ButtonLabel(text, icon) }
}

// A short answer inside a text field. The other two take the whole width and
// would cover what the user types.
@Composable
fun FieldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = OutlinedButton(
    onClick = onClick,
    shape = MaterialTheme.shapes.small,
    contentPadding = PaddingValues(horizontal = 14.dp),
    colors = outlinedColors(MaterialTheme.colorScheme.primary),
    border = outlinedBorder(enabled = true),
    modifier = modifier.padding(end = 8.dp),
) { ButtonLabel(text, icon = null) }

@Composable
private fun outlinedColors(ink: Color) =
    ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = ink)

@Composable
private fun outlinedBorder(enabled: Boolean) =
    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 1f else 0.4f))

@Composable
private fun ButtonLabel(text: String, icon: ImageVector?) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
    }
}

@Composable
fun actionButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.brand.action,
    contentColor = MaterialTheme.brand.onAction,
)

@Composable
fun dangerButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.brand.danger,
    contentColor = MaterialTheme.brand.onDanger,
)
