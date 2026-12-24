package vault.ui.compare

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.PositionPair
import vault.ui.Strings
import vault.ui.components.Badge
import vault.ui.components.PanelCard

@Composable
internal fun PairCard(session: LocalSession, pair: PositionPair, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    PanelCard(modifier, onClick = onOpen) {
        Text(Strings.shot(pair.category), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CardSide(session, pair, entry = true, Modifier.weight(1f))
            CardSide(session, pair, entry = false, Modifier.weight(1f))
        }
        pair.tag?.let { Badge(CompareStrings.tag(it), tagIcon(it)) }
    }
}

@Composable
private fun CardSide(session: LocalSession, pair: PositionPair, entry: Boolean, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PairPhoto(session, pair, entry, Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium))
        SideLabel(
            if (entry) CompareStrings.entry else CompareStrings.exit,
            if (entry) pair.entryEvidence else pair.exitEvidence,
        )
    }
}
