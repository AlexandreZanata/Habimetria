package vault.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import vault.ui.components.LoadingSkeleton
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine

// Placeholder for a card of short rows.
@Composable
internal fun RowsSkeleton() = LoadingSkeleton {
    SkeletonCard { repeat(5) { SkeletonLine(if (it % 2 == 0) 0.6f else 0.45f, 24.dp) } }
}
