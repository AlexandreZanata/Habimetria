package vault.ui.verify

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

data class DetailLine(val label: String, val value: String)

// Label above value, so a long digest wraps at any width and font size.
// Values can be selected and copied.
@Composable
internal fun DetailLines(lines: List<DetailLine>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lines.forEach { line ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(line.label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                SelectionContainer { Text(line.value, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

// Fingerprints in blocks of four, the same on every screen, so two people
// can read them to each other.
internal fun deviceCode(keyId: String): String = keyId.chunked(4).joinToString(" ")
