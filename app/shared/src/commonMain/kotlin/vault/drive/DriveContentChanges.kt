package vault.drive

// What the app learns about folders and files while it sends.

internal fun DriveState.file(folderKey: String, fileKey: String): DriveFile? = folders[folderKey]?.files?.get(fileKey)

internal fun DriveState.withFolder(key: String, folder: DriveFolder): DriveState = copy(folders = folders + (key to folder))

internal fun DriveState.withFile(folderKey: String, fileKey: String, file: DriveFile): DriveState =
    folders[folderKey]?.let { withFolder(folderKey, it.copy(files = it.files + (fileKey to file))) } ?: this

// The PDF counts as saved at once, also while its photos are on their way.
internal fun DriveState.withSavedPdf(ticket: String, at: String): DriveState = copy(reports = reports.map {
    if (it.pending?.ticket == ticket && it.saved == null) it.copy(saved = DriveSaved(DriveContents.PDF, at)) else it
})

// The user deleted this folder in the Drive, and its files went with it.
internal fun DriveState.withoutFolder(key: String): DriveState =
    copy(folders = folders - key).unsaved(photosIn = key) { key == inspectionKey(it.inspectionId) }

// The same for one file, which gets a new ID when it is sent again.
internal fun DriveState.withoutFile(folderKey: String, fileKey: String): DriveState {
    val folder = folders[folderKey] ?: return this
    return withFolder(folderKey, folder.copy(files = folder.files - fileKey))
        .unsaved(photosIn = folderKey) { fileKey == pdfKey(it.reportId) }
}

// No Report may go on saying that something is there after it is gone.
private fun DriveState.unsaved(photosIn: String, pdfOf: (DriveReport) -> Boolean): DriveState = copy(
    reports = reports.map { report ->
        when {
            pdfOf(report) -> report.copy(saved = null)
            holdsPhotosOf(report.inspectionId, photosIn) -> report.copy(saved = report.saved?.copy(contents = DriveContents.PDF))
            else -> report
        }
    }.filter { it.saved != null || it.pending != null },
)

internal fun DriveState.holdsFilesOf(inspectionId: String): Boolean = folders.any { (key, folder) ->
    belongsTo(inspectionId, key) && folder.files.values.any { it.confirmed != null }
}
