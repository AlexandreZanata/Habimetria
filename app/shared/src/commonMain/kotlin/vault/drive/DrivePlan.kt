package vault.drive

import vault.local.ManifestInput
import vault.local.db.LocalReport
import vault.local.reportFileName
import vault.local.reportShotLabel

private const val REPORT_MIME = "application/pdf"

// What one Report becomes in the Drive: folders by key and files in the
// order they leave, the PDF first.
internal class DrivePlan(val folders: Map<String, PlannedFolder>, val files: List<PlannedFile>)

internal data class PlannedFolder(val name: String, val parent: String?)

internal data class PlannedFile(
    val key: String,
    val folder: String,
    val name: String,
    val mime: String,
    // Where it comes from: the Report, or the photo when there is one.
    val photoId: String?,
    val sha256: String,
)

// Built only from what the seal froze, so every run gets the same answer
// and a Property renamed later changes nothing. Rooms are numbered like in
// the PDF, where a Room without photos has no page.
internal fun drivePlan(sealed: ManifestInput, report: LocalReport, contents: DriveContents): DrivePlan {
    val inspection = sealed.inspection
    val here = inspectionKey(inspection.id)
    val folders = linkedMapOf(
        ROOT_KEY to PlannedFolder(ROOT_NAME, null),
        propertyKey(sealed.propertyId) to PlannedFolder(propertyFolderName(sealed.address), ROOT_KEY),
        here to PlannedFolder(inspectionFolderName(inspection.kind, sealed.sealedAtDevice), propertyKey(sealed.propertyId)),
    )
    val pdfName = reportFileName(inspection.kind, sealed.address, sealed.sealedAtDevice, report.versionNumber, "pdf")
    val files = mutableListOf(PlannedFile(pdfKey(report.id), here, pdfName, REPORT_MIME, null, requireNotNull(report.pdfSha256)))
    if (contents == DriveContents.PDF_AND_PHOTOS) {
        folders[photosKey(inspection.id)] = PlannedFolder(PHOTOS_NAME, here)
        val photos = sealed.evidences.sortedWith(compareBy({ it.sequence }, { it.id })).groupBy { it.roomId }
        val rooms = sealed.rooms.sortedWith(compareBy({ it.sort }, { it.id })).filter { it.id in photos }
        val withFindings = sealed.findings.map { it.evidenceId }.toSet()
        rooms.forEachIndexed { index, room ->
            val folder = roomKey(inspection.id, room.id)
            folders[folder] = PlannedFolder(roomFolderName(index + 1, rooms.size, room.label), photosKey(inspection.id))
            val shots = photos.getValue(room.id)
            shots.mapIndexedTo(files) { shot, photo ->
                val label = reportShotLabel(photo.shotCategory, photo.id in withFindings)
                val mime = photoMime(photo.mime)
                PlannedFile(photoKey(photo.id), folder, photoFileName(shot + 1, shots.size, label, mime), mime, photo.id, photo.sha256)
            }
        }
    }
    return DrivePlan(folders, files)
}
