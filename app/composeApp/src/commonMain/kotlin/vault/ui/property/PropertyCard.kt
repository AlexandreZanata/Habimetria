package vault.ui.property

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.ui.components.LoadingSkeleton
import vault.ui.components.PanelCard
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SkeletonThumbnail
import vault.ui.components.SupportingText

private val CoverSize = 76.dp

// Which Property, and what exists for it. The whole card opens its page.
@Composable
internal fun PropertyCard(session: LocalSession, row: PropertyRow, onOpen: () -> Unit) {
    val property = row.property
    PanelCard(onClick = onOpen) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            PropertyCover(session, property, Modifier.size(CoverSize).clip(MaterialTheme.shapes.medium))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(property.nickname.ifBlank { property.address }, style = MaterialTheme.typography.titleMedium)
                if (property.nickname.isNotBlank()) SupportingText(property.address)
                row.status.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
internal fun PropertyListSkeleton() = LoadingSkeleton {
    repeat(3) {
        SkeletonCard {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                SkeletonThumbnail(CoverSize)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonLine(0.9f)
                    SkeletonLine(0.6f, 14.dp)
                }
            }
        }
    }
}
