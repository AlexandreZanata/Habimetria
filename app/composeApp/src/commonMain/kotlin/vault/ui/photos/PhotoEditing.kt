package vault.ui.photos

import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.ShotCategory
import vault.local.db.LocalEvidence

// Deletes one photo and what only made sense with it. "What changed" is
// an answer about the new photo: without any photo of that shot it is
// cleared, so the next one asks again instead of repeating an old answer.
internal suspend fun LocalSession.removePhoto(photo: LocalEvidence) {
    deleteEvidence(photo.id)
    val roomId = photo.roomId ?: return
    val shot = ShotCategory.parse(photo.shotCategory) ?: return
    if (repository.evidencesForRoom(roomId).none { it.shotCategory == shot.name }) compare.clearTag(roomId, shot)
}

// Turns from the stored value, not from the one on screen, so two quick
// taps make two turns.
internal suspend fun LocalSession.turnPhoto(photo: LocalEvidence) {
    val stored = repository.evidencesFor(photo.inspectionId).firstOrNull { it.id == photo.id }
        ?: throw LocalValidationException("evidence not found")
    correctEvidenceOrientation(photo.id, nextRotation(stored.displayRotation))
}
