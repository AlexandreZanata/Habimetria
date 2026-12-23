package vault.ui.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vault.local.LocalSession
import vault.local.PositionPair
import vault.ui.brand.brand

private val HandleWidth = 48.dp

// Entry left of the divider and exit right of it, in the same place.
// `share` is the part of the width that shows the entry; the panel below
// has buttons for it, and a screen reader can adjust the divider.
@Composable
internal fun OverlaidPhotos(
    session: LocalSession,
    pair: PositionPair,
    zoom: CompareZoom,
    share: Float,
    onShare: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val ink = MaterialTheme.brand.onChrome
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SideLabel(CompareStrings.entry, pair.entryEvidence, Modifier.weight(1f), ink)
            SideLabel(CompareStrings.exit, pair.exitEvidence, color = ink)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clip(MaterialTheme.shapes.medium)) {
            PairPhoto(session, pair, entry = false, Modifier.fillMaxSize(), zoom)
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    clipRect(right = size.width * share) { this@drawWithContent.drawContent() }
                },
            ) { PairPhoto(session, pair, entry = true, Modifier.fillMaxSize(), zoom) }
            Divider(share, constraints.maxWidth.toFloat(), onShare, Modifier.offset(x = maxWidth * share - HandleWidth / 2))
        }
    }
}

// `width` is how far, in pixels, the divider can travel.
@Composable
private fun Divider(share: Float, width: Float, onShare: (Float) -> Unit, modifier: Modifier) {
    val current by rememberUpdatedState(share)
    val change by rememberUpdatedState(onShare)
    Box(
        modifier.width(HandleWidth).fillMaxHeight()
            .pointerInput(width) {
                detectHorizontalDragGestures { pointer, amount ->
                    pointer.consume()
                    if (width > 0f) change((current + amount / width).coerceIn(0f, 1f))
                }
            }
            .semantics {
                contentDescription = CompareStrings.divider
                stateDescription = CompareStrings.dividerState((share * 100).roundToInt())
                progressBarRangeInfo = ProgressBarRangeInfo(share, 0f..1f)
                setProgress { target ->
                    change(target.coerceIn(0f, 1f))
                    true
                }
            }
            .focusable(),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.brand.action))
        Icon(
            Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null,
            tint = MaterialTheme.brand.onAction,
            modifier = Modifier.background(MaterialTheme.brand.action, CircleShape).padding(6.dp).size(24.dp),
        )
    }
}
