package vault.ui.photos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.Strings
import vault.ui.brand.brand

// Over the dark background in both themes: which photo this is and how
// to move, for hands that cannot swipe too.
@Composable
internal fun ViewerBar(title: String, number: Int, total: Int, onClose: () -> Unit, onMove: (Int) -> Unit = {}) {
    val ink = MaterialTheme.brand.onChrome
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarButton(Icons.Filled.Close, Strings.close, onClose)
        Column(Modifier.weight(1f).padding(horizontal = 4.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(title, color = ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            if (total > 0) Text(PhotosStrings.position(number, total), color = ink, style = MaterialTheme.typography.bodyMedium)
        }
        if (total > 1) {
            BarButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, PhotosStrings.previousPhoto, { onMove(-1) }, enabled = number > 1)
            BarButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, PhotosStrings.nextPhoto, { onMove(1) }, enabled = number < total)
        }
    }
}

@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val ink = MaterialTheme.brand.onChrome
    IconButton(
        onClick, enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = ink, disabledContentColor = ink.copy(alpha = 0.38f)),
    ) { Icon(icon, label) }
}
