package vault.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import kotlin.time.Instant

@Serializable
enum class CaptureTarget { INSPECTION, OCCURRENCE }

// Everything needed to file a photo without the screen that asked for it.
// The ID is fixed before the camera opens, so a retry after a crash can
// never store the same shot twice.
@Serializable
data class PendingCapture(
    val photoId: String,
    val target: CaptureTarget,
    val ownerId: String,
    val roomId: String? = null,
    val category: String? = null,
    val startedAtDevice: String,
)

// Shots handed to the camera app live here until they are safely stored.
// The camera may take the whole process down; the record on disk is what
// brings the photo back on the next start.
class PendingCaptures(
    private val fs: FileSystem,
    private val filesDir: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun dir(): Path = "$filesDir/$PENDING_CAPTURES_DIR".toPath()

    private fun record(photoId: String): Path = dir() / "$photoId.json"

    fun photoPath(photoId: String): String = (dir() / "$photoId.jpg").toString()

    fun begin(capture: PendingCapture) {
        fs.createDirectories(dir())
        val tmp = dir() / "${capture.photoId}.json.tmp"
        fs.write(tmp) { writeUtf8(json.encodeToString(PendingCapture.serializer(), capture)) }
        fs.atomicMove(tmp, record(capture.photoId))
    }

    fun list(): List<PendingCapture> = fs.listOrNull(dir()).orEmpty()
        .filter { it.name.endsWith(".json") }
        .mapNotNull { file ->
            try {
                json.decodeFromString(PendingCapture.serializer(), fs.read(file) { readUtf8() })
            } catch (_: Exception) {
                null
            }
        }
        .sortedBy { it.startedAtDevice }

    // A retry and startup recovery both require a complete camera file.
    // An I/O error is different from a missing or truncated shot.
    fun readPhoto(photoId: String): ByteArray? {
        val path = photoPath(photoId).toPath()
        val size = fs.metadataOrNull(path)?.size ?: return null
        return if (size > 0) fs.read(path) { readByteArray() }.takeIf(::isCompleteJpeg) else null
    }

    // The camera writes the file when the user accepts the shot, so its
    // own time is closer to the shutter than the moment of recovery.
    fun photoTimeDevice(photoId: String): String? =
        fs.metadataOrNull(photoPath(photoId).toPath())?.lastModifiedAtMillis
            ?.let { Instant.fromEpochMilliseconds(it).toString() }

    fun finish(photoId: String) {
        fs.delete(photoPath(photoId).toPath(), mustExist = false)
        fs.delete(record(photoId), mustExist = false)
    }
}

const val PENDING_CAPTURES_DIR = "vault/pending"
