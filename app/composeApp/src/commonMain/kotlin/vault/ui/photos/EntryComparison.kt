package vault.ui.photos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import vault.local.CompareTag
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.StoredPhoto
import vault.ui.components.SupportingText

private val answers = listOf(CompareTag.NO_CHANGE, CompareTag.WEAR, CompareTag.CHANGED)

// How this shot looked at the entry, so the same angle can be repeated.
@Composable
internal fun EntryReference(session: LocalSession, shot: ShotCategory, photo: LocalEvidence?, onOpen: (ShotCategory) -> Unit) {
    if (photo == null) {
        SupportingText(PhotosStrings.noEntryPhoto)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SupportingText(PhotosStrings.entryLooked)
        StoredPhoto(
            session, photo.id, PhotosStrings.entryPhoto(shot),
            Modifier.widthIn(max = 220.dp).aspectRatio(4f / 3f).clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button) { onOpen(shot) },
            rotation = photo.displayRotation,
        )
    }
}

// The user's own answer about the two photos. Nothing is preselected, it
// may stay open, and tapping the chosen answer again takes it back.
@Composable
internal fun ChangeQuestion(answer: CompareTag?, enabled: Boolean, onAnswer: (CompareTag?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(PhotosStrings.whatChanged, style = MaterialTheme.typography.titleSmall)
        ChipGroup {
            answers.forEach { tag ->
                ChoiceChip(
                    PhotosStrings.tag(tag), selected = tag == answer, enabled = enabled,
                    onClick = { onAnswer(tag.takeIf { it != answer }) },
                )
            }
        }
    }
}
