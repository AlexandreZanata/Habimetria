package vault.ui.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.FindingRow
import vault.local.LocalSession
import vault.local.db.LocalEvidence
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.ButtonPair
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.StoredPhoto
import vault.ui.components.SupportingText
import vault.ui.photos.PhotosStrings

// One problem as it will be printed: photo, type, Room and note.
@Composable
internal fun ReviewProblem(
    session: LocalSession,
    row: FindingRow,
    photo: LocalEvidence?,
    enabled: Boolean,
    onPhoto: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) = PanelCard {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        StoredPhoto(
            session, row.evidenceId, ReviewStrings.problemPhoto(row.label, row.roomLabel),
            Modifier.size(80.dp).clip(MaterialTheme.shapes.medium)
                .clickable(enabled, onClickLabel = PhotosStrings.zoomIn, role = Role.Button, onClick = onPhoto),
            rotation = photo?.displayRotation ?: 0,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.label, style = MaterialTheme.typography.titleSmall)
            SupportingText(row.roomLabel)
            row.note?.takeIf { it.isNotBlank() }?.let { BodyText(it) }
        }
    }
    // Read aloud, each button says which problem it is about.
    ButtonPair(
        secondary = {
            SecondaryButton(
                Strings.remove, onRemove, Modifier.semantics { contentDescription = ReviewStrings.removeProblem(row.label, row.roomLabel) },
                icon = Icons.Outlined.DeleteOutline, enabled = enabled, destructive = true,
            )
        },
        primary = {
            SecondaryButton(
                Strings.edit, onEdit, Modifier.semantics { contentDescription = ReviewStrings.editProblem(row.label, row.roomLabel) },
                icon = Icons.Outlined.Edit, enabled = enabled,
            )
        },
    )
}
