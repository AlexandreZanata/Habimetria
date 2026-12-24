package vault.ui.concluded

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.ui.brand.brand
import vault.ui.components.StoredPhoto
import vault.ui.photos.PhotosStrings

// One photo with what it shows. The description carries everything the
// caption says, plus the Room and the names of its problems.
@Composable
internal fun RecordPhoto(
    session: LocalSession,
    room: ConcludedRoom,
    photo: LocalEvidence,
    number: Int,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val problems = room.problemsOf(photo.id)
    val shot = PhotosStrings.shotOrOther(ShotCategory.parse(photo.shotCategory), problems.isNotEmpty())
    Column(
        modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StoredPhoto(
            session, photo.id,
            PhotosStrings.photo(room.label, shot, number, room.photos.size, problems.map { it.label }),
            Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium),
            rotation = photo.displayRotation,
        )
        Row(
            Modifier.clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (problems.isNotEmpty()) Icon(Icons.Outlined.ReportProblem, null, Modifier.size(18.dp), tint = MaterialTheme.brand.warning)
            Text(shot, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
