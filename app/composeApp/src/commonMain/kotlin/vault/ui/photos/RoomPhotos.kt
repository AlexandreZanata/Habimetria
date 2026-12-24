package vault.ui.photos

import vault.local.ShotCategory
import vault.local.db.LocalEvidence

// Photos of one Room as the screen shows them: by suggested shot, then
// the ones without a shot, which are the photos of problems.
internal class RoomPhotos(photos: List<LocalEvidence>) {
    private val byShot: Map<ShotCategory?, List<LocalEvidence>> =
        photos.sortedBy { it.sequence }.groupBy { ShotCategory.parse(it.shotCategory) }

    val others: List<LocalEvidence> = byShot[null].orEmpty()

    // The viewer moves through the Room in the order of the checklist.
    val ids: List<String> = (ShotCategory.all().flatMap(::of) + others).map { it.id }

    fun of(shot: ShotCategory): List<LocalEvidence> = byShot[shot].orEmpty()

    // The photo that stands for this shot in the comparison.
    fun latest(shot: ShotCategory): LocalEvidence? = of(shot).lastOrNull()

    fun find(photoId: String?): LocalEvidence? = byShot.values.firstNotNullOfOrNull { list -> list.find { it.id == photoId } }
}
