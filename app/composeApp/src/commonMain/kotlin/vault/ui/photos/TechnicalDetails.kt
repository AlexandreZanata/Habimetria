package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import vault.local.db.LocalEvidence
import vault.local.deviceUtcOffsetMinutes
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// Time and place as the phone informed them, closed by default.
@Composable
internal fun TechnicalDetails(photo: LocalEvidence, open: Boolean, onToggle: () -> Unit) {
    val offset = remember { deviceUtcOffsetMinutes() }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        SecondaryButton(
            PhotosStrings.technicalDetails, onToggle,
            icon = if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            modifier = Modifier.semantics { stateDescription = if (open) PhotosStrings.expanded else PhotosStrings.collapsed },
        )
        if (open) {
            Column(
                Modifier.padding(top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) { PhotoDetailsStrings.lines(photo, offset).forEach { SupportingText(it) } }
        }
    }
}
