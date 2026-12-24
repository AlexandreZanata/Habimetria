package vault.ui.photos

import vault.local.FindingRow
import vault.local.LocalSession
import vault.local.ShotCategory
import vault.local.db.LocalEvidence

// Photos of one Inspection with what the viewer says about each.
internal class ViewerData(
    val photos: Map<String, LocalEvidence>,
    private val rooms: Map<String, String>,
    private val problems: Map<String, List<FindingRow>>,
) {
    fun problemsOf(photoId: String): List<FindingRow> = problems[photoId].orEmpty()

    fun shot(photo: LocalEvidence): String =
        PhotosStrings.shotOrOther(ShotCategory.parse(photo.shotCategory), problemsOf(photo.id).isNotEmpty())

    // "Sala · Piso"; photos from older versions may have no Room.
    fun place(photo: LocalEvidence): String = listOfNotNull(rooms[photo.roomId], shot(photo)).joinToString(" · ")

    fun describe(photo: LocalEvidence, number: Int, total: Int): String {
        val room = rooms[photo.roomId] ?: PhotosStrings.withoutRoom
        return PhotosStrings.photo(room, shot(photo), number, total, problemsOf(photo.id).map { it.label })
    }
}

internal suspend fun LocalSession.viewerData(inspectionId: String) = ViewerData(
    photos = repository.evidencesFor(inspectionId).associateBy { it.id },
    rooms = repository.roomsFor(inspectionId).associate { it.id to it.label },
    problems = findings.findingRows(inspectionId).groupBy { it.evidenceId },
)
