package vault.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

private val Gap = 8.dp

// Two actions about the same thing. Each takes half of the width: the way
// out or the lighter one on the left, the main one on the right. When a
// label does not fit in its half on one line, both take the whole width
// instead, the main one first, so no word is broken or cut.
@Composable
fun ButtonPair(
    secondary: @Composable () -> Unit,
    primary: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) = Layout(
    content = {
        secondary()
        primary()
    },
    modifier = modifier.fillMaxWidth(),
    measurePolicy = PairPolicy,
)

private object PairPolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (secondary, primary) = measurables
        val gap = Gap.roundToPx()
        val width = constraints.maxWidth
        val half = (width - gap) / 2
        if (measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= half }) {
            val same = Constraints.fixed(half, measurables.maxOf { it.maxIntrinsicHeight(half) })
            val left = secondary.measure(same)
            val right = primary.measure(same)
            return layout(width, left.height) {
                left.placeRelative(0, 0)
                right.placeRelative(width - half, 0)
            }
        }
        val whole = Constraints(minWidth = width, maxWidth = width)
        val top = primary.measure(whole)
        val bottom = secondary.measure(whole)
        return layout(width, top.height + gap + bottom.height) {
            top.placeRelative(0, 0)
            bottom.placeRelative(0, top.height + gap)
        }
    }
}
