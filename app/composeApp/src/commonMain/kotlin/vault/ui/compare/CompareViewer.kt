package vault.ui.compare

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vault.local.LocalSession
import vault.local.PositionPair
import vault.ui.Strings
import vault.ui.components.ButtonPair
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.photos.ViewerBar

private const val PANEL_SHARE = 0.46f
private const val SHARE_STEP = 0.1f

// One pair at a time, as large as the screen allows. `pairs` keeps the
// order of the moment it was opened, so marking a pair never makes it
// vanish from under the user.
@Composable
internal fun CompareViewer(
    session: LocalSession,
    tenancyId: String?,
    pairs: List<PositionPair>,
    current: String,
    onMove: (String) -> Unit,
    onClose: () -> Unit,
    onChanged: () -> Unit,
) {
    val index = pairs.indexOfFirst { it.key == current }
    if (index < 0) return
    val pair = pairs[index]
    var overlay by rememberSaveable { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim).windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val sideways = maxWidth > maxHeight && maxWidth >= 600.dp
            val panel = if (sideways) Modifier.width(320.dp).fillMaxHeight() else Modifier.fillMaxWidth().heightIn(max = maxHeight * PANEL_SHARE)
            Column {
                ViewerBar(
                    CompareStrings.place(pair.roomLabel, Strings.shot(pair.category)), index + 1, pairs.size, onClose,
                    onMove = { step -> pairs.getOrNull(index + step)?.let { onMove(it.key) } },
                )
                // Zoom, divider and errors belong to one pair only.
                key(pair.key) {
                    PairPage(session, tenancyId, pair, overlay, { overlay = it }, sideways, panel, onChanged)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PairPage(
    session: LocalSession,
    tenancyId: String?,
    pair: PositionPair,
    overlay: Boolean,
    onOverlay: (Boolean) -> Unit,
    sideways: Boolean,
    panel: Modifier,
    onChanged: () -> Unit,
) {
    val zoom = remember { CompareZoom() }
    var share by rememberSaveable { mutableFloatStateOf(0.5f) }
    val both = pair.entryEvidence != null && pair.exitEvidence != null
    val overlaid = overlay && both
    val gesture = rememberTransformableState { _, change, pan, _ -> zoom.transform(change, pan) }
    val photos = @Composable { modifier: Modifier ->
        val area = modifier.padding(horizontal = 12.dp, vertical = 8.dp).transformable(gesture, canPan = { zoom.canZoomOut })
        if (overlaid) {
            OverlaidPhotos(session, pair, zoom, share, { share = it }, area)
        } else {
            SideBySidePhotos(session, pair, zoom, area)
        }
    }
    val controls = @Composable {
        Surface(panel, color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ViewModes(overlaid, both, onOverlay)
                if (overlaid) {
                    ButtonPair(
                        { SecondaryButton(CompareStrings.moreEntry, { share = (share + SHARE_STEP).coerceAtMost(1f) }, enabled = share < 1f) },
                        { SecondaryButton(CompareStrings.moreExit, { share = (share - SHARE_STEP).coerceAtLeast(0f) }, enabled = share > 0f) },
                    )
                }
                TagChooser(session, tenancyId, pair, rememberActionRunner(), onChanged)
                ButtonPair(
                    { SecondaryButton(CompareStrings.zoomOut, zoom::zoomOut, enabled = zoom.canZoomOut) },
                    { SecondaryButton(CompareStrings.zoomIn, zoom::zoomIn, enabled = zoom.canZoomIn) },
                )
            }
        }
    }
    if (sideways) {
        Row(Modifier.fillMaxSize()) { photos(Modifier.weight(1f).fillMaxHeight()); controls() }
    } else {
        Column(Modifier.fillMaxSize()) { photos(Modifier.weight(1f).fillMaxWidth()); controls() }
    }
}

@Composable
private fun ViewModes(overlaid: Boolean, both: Boolean, onOverlay: (Boolean) -> Unit) {
    ChipGroup {
        ChoiceChip(CompareStrings.sideBySide, !overlaid, { onOverlay(false) })
        ChoiceChip(CompareStrings.overlay, overlaid, { onOverlay(true) }, enabled = both)
    }
    if (!both) SupportingText(CompareStrings.overlayNeedsBoth)
}
