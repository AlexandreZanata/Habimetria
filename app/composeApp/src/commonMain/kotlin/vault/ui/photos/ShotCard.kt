package vault.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.ui.Strings
import vault.ui.brand.brand
import vault.ui.components.ButtonPair
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// One suggested shot: what to photograph, the photos already taken and,
// in an exit, how it looked at the entry and what changed.
@Composable
internal fun ShotCard(
    session: LocalSession,
    data: RoomData,
    shot: ShotCategory,
    savedId: String?,
    enabled: Boolean,
    actions: RoomActions,
) {
    val photos = data.photos.of(shot)
    val notApplicable = shot in data.progress.notApplicable
    PanelCard {
        Text(Strings.shot(shot), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        ShotState(photos.size, notApplicable)
        if (photos.isEmpty() && !notApplicable) SupportingText(PhotosStrings.tip(shot))
        if (data.linkedToEntry && !notApplicable) EntryReference(session, shot, data.entryPhotos[shot], actions.openEntryPhoto)
        if (photos.isNotEmpty()) PhotoStrip(session, data, photos, actions.openPhoto)
        photos.find { it.id == savedId }?.let { SavedPhoto(data.problemsOf(it.id), it, enabled, actions) }
        if (photos.isNotEmpty() && !notApplicable && data.entryPhotos[shot] != null) {
            ChangeQuestion(data.tags[shot], enabled) { actions.answerChange(shot, it) }
        }
        ShotButtons(shot, taken = photos.isNotEmpty(), notApplicable, enabled, actions)
    }
}

@Composable
private fun ShotState(count: Int, notApplicable: Boolean) {
    val (icon, text) = when {
        notApplicable -> Icons.Outlined.RemoveCircleOutline to PhotosStrings.notApplicable
        count == 0 -> Icons.Outlined.RadioButtonUnchecked to PhotosStrings.shotMissing
        else -> Icons.Filled.CheckCircle to Strings.photos(count)
    }
    val done = count > 0 && !notApplicable
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon, contentDescription = null, modifier = Modifier.size(20.dp),
            tint = if (done) MaterialTheme.brand.success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ShotButtons(shot: ShotCategory, taken: Boolean, notApplicable: Boolean, enabled: Boolean, actions: RoomActions) {
    if (notApplicable) {
        SecondaryButton(
            Strings.undo, { actions.setApplicable(shot, true) }, enabled = enabled,
            modifier = Modifier.semantics { contentDescription = PhotosStrings.undoNotApplicable(shot) },
        )
        return
    }
    if (taken) {
        SecondaryButton(
            PhotosStrings.anotherPhoto, { actions.photograph(shot) },
            Modifier.semantics { contentDescription = PhotosStrings.anotherPhotoOf(shot) }, Icons.Outlined.AddAPhoto, enabled,
        )
        return
    }
    // The card says which shot; read aloud, each button says it too.
    ButtonPair(
        secondary = {
            SecondaryButton(
                PhotosStrings.notHere, { actions.setApplicable(shot, false) }, enabled = enabled,
                modifier = Modifier.semantics { contentDescription = PhotosStrings.notApplicableTo(shot) },
            )
        },
        primary = {
            SecondaryButton(
                PhotosStrings.photograph, { actions.photograph(shot) },
                Modifier.semantics { contentDescription = PhotosStrings.photograph(shot) }, Icons.Outlined.PhotoCamera, enabled,
            )
        },
    )
}
