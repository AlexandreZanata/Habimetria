package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.nav.useSideBySide
import vault.nav.windowClassFor

// The main action and the one that is always available. Side by side when
// there is width, so a phone lying down keeps room for the photos.
@Composable
internal fun FooterActions(primary: @Composable (Modifier) -> Unit, secondary: (@Composable (Modifier) -> Unit)?) {
    BoxWithConstraints {
        if (secondary != null && useSideBySide(windowClassFor(maxWidth.value.toInt()))) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                primary(Modifier.weight(1f))
                secondary(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                primary(Modifier)
                secondary?.invoke(Modifier)
            }
        }
    }
}
