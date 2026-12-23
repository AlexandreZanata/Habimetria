package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.ui.components.ErrorNotice
import vault.ui.components.ListScreen
import vault.ui.components.Loader
import vault.ui.components.LoadingSkeleton
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SkeletonThumbnail
import vault.ui.components.rememberLoadingVisible

// Shown by the Room list and by one Room until their first data arrives,
// or with the reason when it cannot.
@Composable
internal fun RoomsLoading(data: Loader<*>) {
    val visible = rememberLoadingVisible(data.error == null)
    ListScreen {
        item { ErrorNotice(data.error, onRetry = data::reload) }
        if (visible) item { RoomsSkeleton() }
    }
}

@Composable
private fun RoomsSkeleton() = LoadingSkeleton {
    SkeletonLine(0.4f, height = 24.dp)
    repeat(4) {
        SkeletonCard {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                SkeletonThumbnail(64.dp)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonLine(0.5f)
                    SkeletonLine(0.8f)
                }
            }
        }
    }
}
