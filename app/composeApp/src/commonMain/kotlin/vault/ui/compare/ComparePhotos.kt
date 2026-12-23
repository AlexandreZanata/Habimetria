package vault.ui.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import vault.local.LocalSession
import vault.local.PositionPair
import vault.local.db.LocalEvidence
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.Strings
import vault.ui.brand.brand
import vault.ui.components.StoredPhoto

// One side of a pair, with the turn the user gave that photo. A side that
// was never photographed says so in place of the picture.
@Composable
internal fun PairPhoto(
    session: LocalSession,
    pair: PositionPair,
    entry: Boolean,
    modifier: Modifier = Modifier,
    zoom: CompareZoom? = null,
) {
    val evidence = if (entry) pair.entryEvidence else pair.exitEvidence
    if (evidence == null) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text(
                if (entry) CompareStrings.noEntryPhoto else CompareStrings.noExitPhoto,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(8.dp),
            )
        }
        return
    }
    if (zoom == null) {
        // In the list the labels around the picture already say it all.
        StoredPhoto(session, evidence.id, null, modifier, rotation = evidence.displayRotation)
        return
    }
    val side = if (entry) CompareStrings.entry else CompareStrings.exit
    val description = CompareStrings.photo(side, pair.roomLabel, Strings.shot(pair.category))
    Box(modifier.clipToBounds().onSizeChanged { zoom.viewport = it.toSize() }) {
        StoredPhoto(
            session, evidence.id, description,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            },
            rotation = evidence.displayRotation,
            large = true,
            onScrim = true,
        )
    }
}

@Composable
internal fun SideBySidePhotos(session: LocalSession, pair: PositionPair, zoom: CompareZoom, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(true, false).forEach { entry ->
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SideLabel(
                    if (entry) CompareStrings.entry else CompareStrings.exit,
                    if (entry) pair.entryEvidence else pair.exitEvidence,
                    color = MaterialTheme.brand.onChrome,
                )
                PairPhoto(
                    session, pair, entry,
                    Modifier.weight(1f).fillMaxWidth().clip(MaterialTheme.shapes.medium),
                    zoom = zoom,
                )
            }
        }
    }
}

@Composable
internal fun SideLabel(name: String, evidence: LocalEvidence?, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val offset = remember { deviceUtcOffsetMinutes() }
    Text(
        CompareStrings.side(name, formatDeviceDate(evidence?.capturedAtDevice, offset)),
        modifier,
        color = color,
        style = MaterialTheme.typography.labelLarge,
    )
}
