package vault.ui.start

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// A Room that exists only in the answers: nothing is lost by removing it,
// so no question is asked.
@Composable
internal fun AddedRoomRow(label: String, enabled: Boolean, onRename: () -> Unit, onRemove: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(label, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.titleSmall)
    IconButton(onRename, enabled = enabled) { Icon(Icons.Outlined.Edit, RoomStrings.rename(label)) }
    IconButton(onRemove, enabled = enabled) { Icon(Icons.Outlined.Close, RoomStrings.remove(label)) }
}
