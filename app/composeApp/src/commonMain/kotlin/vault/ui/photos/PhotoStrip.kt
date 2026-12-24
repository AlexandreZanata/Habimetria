package vault.ui.photos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.ui.brand.brand
import vault.ui.components.StoredPhoto

// Photos of one shot. Each opens the viewer; a warning icon marks the
// ones with a problem, which the description names.
@Composable
internal fun PhotoStrip(session: LocalSession, data: RoomData, photos: List<LocalEvidence>, onOpen: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(photos, key = { _, photo -> photo.id }) { index, photo ->
            val problems = data.problemsOf(photo.id).map { it.label }
            val shot = PhotosStrings.shotOrOther(ShotCategory.parse(photo.shotCategory), problems.isNotEmpty())
            PhotoThumb(
                session, photo, PhotosStrings.photo(data.room.label, shot, index + 1, photos.size, problems),
                marked = problems.isNotEmpty(), onClick = { onOpen(photo.id) },
            )
        }
    }
}

@Composable
internal fun PhotoThumb(session: LocalSession, photo: LocalEvidence, description: String, marked: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(80.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick),
    ) {
        StoredPhoto(session, photo.id, description, Modifier.fillMaxSize(), rotation = photo.displayRotation)
        if (marked) {
            Surface(
                Modifier.align(Alignment.BottomEnd).padding(4.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.brand.warningContainer,
                contentColor = MaterialTheme.brand.warning,
            ) { Icon(Icons.Outlined.ReportProblem, contentDescription = null, modifier = Modifier.padding(3.dp).size(16.dp)) }
        }
    }
}
