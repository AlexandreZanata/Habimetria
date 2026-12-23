package vault.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vault.local.JourneyStep
import vault.ui.Strings
import vault.ui.brand.brand

private const val COLLAPSE_FONT_SCALE = 1.3f
private val NumberSize = 22.dp
private val ItemPadding = 6.dp
private val RowPadding = 12.dp

// Where the user is in the four steps. Finished steps are buttons back.
// When the four labels do not fit, one sentence replaces them and opens
// the finished steps as a menu.
@Composable
internal fun JourneyHeader(current: JourneyStep, onStep: (JourneyStep) -> Unit) {
    val brand = MaterialTheme.brand
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    BoxWithConstraints(Modifier.fillMaxWidth().background(brand.chrome).windowInsetsPadding(sides)) {
        if (LocalDensity.current.fontScale > COLLAPSE_FONT_SCALE || stepsWidth() > constraints.maxWidth) {
            CollapsedSteps(current, onStep)
        } else {
            Row(
                Modifier.fillMaxWidth().padding(start = RowPadding, end = RowPadding, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                JourneyStep.entries.forEach { step -> StepItem(step, current, onStep) }
            }
        }
    }
}

// Pixels the four numbered labels need in one line.
@Composable
private fun stepsWidth(): Int {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val labels = JourneyStep.entries.sumOf { measurer.measure(Strings.step(it), style, maxLines = 1).size.width }
    val around = (NumberSize + ItemPadding * 3) * JourneyStep.entries.size + RowPadding * 2
    return labels + with(LocalDensity.current) { around.roundToPx() }
}

@Composable
private fun CollapsedSteps(current: JourneyStep, onStep: (JourneyStep) -> Unit) {
    val ink = MaterialTheme.brand.onChrome
    val done = JourneyStep.entries.filter { it < current }
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .then(if (done.isEmpty()) Modifier else Modifier.clickable(role = Role.Button) { open = true })
            .heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Strings.stepOf(current.ordinal + 1, JourneyStep.entries.size, Strings.step(current)),
            Modifier.weight(1f), color = ink, style = MaterialTheme.typography.titleSmall,
        )
        if (done.isNotEmpty()) Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = ink)
    }
    DropdownMenu(open, onDismissRequest = { open = false }) {
        done.forEach { step ->
            DropdownMenuItem({ Text(Strings.step(step)) }, onClick = {
                open = false
                onStep(step)
            })
        }
    }
}

@Composable
private fun StepItem(step: JourneyStep, current: JourneyStep, onStep: (JourneyStep) -> Unit) {
    val brand = MaterialTheme.brand
    val active = step == current
    val done = step < current
    val ink = if (active || done) brand.onChrome else brand.featuredAccent
    val description = Strings.stepDescription(step, done = done, active = active)
    Row(
        Modifier.clip(MaterialTheme.shapes.small)
            .then(if (done) Modifier.clickable { onStep(step) } else Modifier)
            .heightIn(min = 48.dp).padding(horizontal = ItemPadding)
            .clearAndSetSemantics {
                contentDescription = description
                selected = active
                if (done) {
                    role = Role.Button
                    onClick { onStep(step); true }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(ItemPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(NumberSize).clip(CircleShape)
                .background(if (active) brand.chromeTile else brand.onChrome.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = brand.onChrome, modifier = Modifier.size(14.dp))
            } else {
                Text(
                    "${step.ordinal + 1}",
                    color = if (active) brand.onChromeTile else ink,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(Strings.step(step), color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
