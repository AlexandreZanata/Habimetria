package vault.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable

// Filters the list below it while the user types.
@Composable
fun SearchField(query: String, onChange: (String) -> Unit, label: String, clearLabel: String) = VaultTextField(
    value = query,
    onValueChange = onChange,
    label = label,
    leadingIcon = Icons.Outlined.Search,
    trailing = if (query.isEmpty()) {
        null
    } else {
        { IconButton({ onChange("") }) { Icon(Icons.Filled.Close, clearLabel) } }
    },
)
