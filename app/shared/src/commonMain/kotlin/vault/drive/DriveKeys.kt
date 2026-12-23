package vault.drive

// Folders are found again by these keys, never by name: two Properties or
// Rooms with the same name stay apart, and the user may rename any of them.
internal const val ROOT_KEY = "root"

internal fun propertyKey(propertyId: String) = "property:$propertyId"
internal fun inspectionKey(inspectionId: String) = "inspection:$inspectionId"
internal fun photosKey(inspectionId: String) = "photos:$inspectionId"
internal fun roomKey(inspectionId: String, roomId: String) = "${roomKeys(inspectionId)}$roomId"

internal fun pdfKey(reportId: String) = "pdf:$reportId"
internal fun photoKey(evidenceId: String) = "photo:$evidenceId"

internal fun holdsPhotosOf(inspectionId: String, folderKey: String): Boolean =
    folderKey == photosKey(inspectionId) || folderKey.startsWith(roomKeys(inspectionId))

internal fun belongsTo(inspectionId: String, folderKey: String): Boolean =
    folderKey == inspectionKey(inspectionId) || holdsPhotosOf(inspectionId, folderKey)

private fun roomKeys(inspectionId: String) = "room:$inspectionId:"
