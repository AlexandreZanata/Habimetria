package vault.drive

import kotlinx.serialization.Serializable

// What Google says about one file or folder.
@Serializable
internal data class DriveItem(
    val id: String,
    // Folders have no size and no digest.
    val size: Long? = null,
    val md5Checksum: String? = null,
    val sha256Checksum: String? = null,
    val webViewLink: String? = null,
    val trashed: Boolean = false,
) {
    // Enough to tell whether it is the file of the phone.
    val isInformed: Boolean get() = size != null && (sha256Checksum != null || md5Checksum != null)

    // MD5 only stands in when Google does not inform SHA-256.
    fun matches(id: String, file: DriveUpload): Boolean = this.id == id && size == file.size &&
        (sha256Checksum?.equals(file.sha256, ignoreCase = true) ?: md5Checksum.equals(file.md5, ignoreCase = true))
}

internal const val ITEM_FIELDS = "id,size,md5Checksum,sha256Checksum,webViewLink,trashed"
