package vault.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalEvidence
import vault.local.db.LocalInspection
import vault.local.db.LocalProperty
import vault.local.db.LocalRoom
import vault.local.db.LocalTenancy
import vault.local.db.VaultDatabase
import vault.queue.CaptureStore
import vault.queue.QueueItem

// Name of the Property and of the Room for photos without one.
const val IMPORTED_PHOTOS_LABEL = "Fotos importadas"

// QueueMigration imports legacy queue.json rows into the local vault
// without discarding photos. Missing files are reported, never silently
// dropped. One-shot: the queue is cleared and a marker is written so a
// restart cannot duplicate the import. A crash before the marker is safe
// too: ids derive from the queue, so a second run reuses the originals
// already copied and recognizes the rows already committed.
@Serializable
data class QueueMigrationMarker(
    val inspectionId: String,
    val imported: Int,
    val missingFiles: List<String>,
    val migratedAtDevice: String,
)

data class QueueMigrationReport(
    val inspectionId: String,
    val imported: Int,
    val missingFiles: List<String>,
    val skippedAlreadyMigrated: Boolean = false,
)

class QueueMigration(
    private val fs: FileSystem,
    private val filesDir: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun markerPath(): String = "$filesDir/vault/queue-migrated.json"

    fun alreadyMigrated(): Boolean = fs.exists(markerPath().toPath())

    suspend fun migrate(
        queue: CaptureStore,
        db: VaultDatabase,
        originals: OriginalStore,
        derivatives: DerivativeStore? = null,
    ): QueueMigrationReport {
        if (alreadyMigrated()) {
            val marker = json.decodeFromString<QueueMigrationMarker>(
                fs.read(markerPath().toPath()) { readUtf8() },
            )
            return QueueMigrationReport(marker.inspectionId, 0, emptyList(), true)
        }
        // Strict: a corrupt queue throws instead of silently skipping
        // photos that may still sit on disk.
        val items = queue.loadStrict()
        if (items.isEmpty()) return QueueMigrationReport("", 0, emptyList())

        val key = stableId(items.joinToString("\n") { it.localId })
        val inspectionId = "ins_$key"
        if (db.inspectionDao().get(inspectionId) == null) {
            val photos = copyPhotos(items, key, originals, derivatives)
            if (photos.isNotEmpty()) localWrite { commit(db, key, inspectionId, photos) }
        }
        val rows = db.evidenceDao().listForInspection(inspectionId).map { it.id }.toSet()
        val missing = items.filterIndexed { index, item -> evidenceId(key, index, item) !in rows }.map { it.localId }
        val report = QueueMigrationReport(if (rows.isEmpty()) "" else inspectionId, rows.size, missing)

        queue.save(emptyList())
        writeMarker(QueueMigrationMarker(report.inspectionId, report.imported, missing, deviceNowIso()))
        return report
    }

    private data class ImportedPhoto(val id: String, val item: QueueItem, val size: Long, val sha256: String)

    private fun copyPhotos(
        items: List<QueueItem>,
        key: String,
        originals: OriginalStore,
        derivatives: DerivativeStore?,
    ): List<ImportedPhoto> = items.mapIndexedNotNull { index, item ->
        val source = item.filePath.toPath()
        // An empty file holds no photo: it is reported like a missing one.
        if ((fs.metadataOrNull(source)?.size ?: 0L) == 0L) return@mapIndexedNotNull null
        val bytes = fs.read(source) { readByteArray() }
        val id = evidenceId(key, index, item)
        // Copied by an earlier run that died before its rows.
        if (!fs.exists(originals.originalPath(id).toPath())) originals.storeOriginal(id, bytes)
        try {
            derivatives?.ensureDerivatives(id, bytes)
        } catch (_: Exception) {
            // Thumb failure never loses the photo; views fall back
            // to the original and retry lazily.
        }
        ImportedPhoto(id, item, bytes.size.toLong(), originals.sha256Of(bytes))
    }

    private suspend fun commit(db: VaultDatabase, key: String, inspectionId: String, photos: List<ImportedPhoto>) {
        val now = deviceNowIso()
        val property = LocalProperty(id = "prop_$key", address = IMPORTED_PHOTOS_LABEL, createdAtDevice = now)
        val tenancy = LocalTenancy("ten_$key", property.id, "entry", now)
        val inspection = LocalInspection(inspectionId, tenancy.id, KIND_ENTRY, STATUS_DRAFT, now, null, property.id)
        val rooms = photos.map { roomLabel(it.item) }.distinct().mapIndexed { sort, label ->
            val id = stableId("$key:room:$label")
            LocalRoom("room_$id", inspectionId, "room_$id", label, sort, naCategories = "")
        }
        val roomIds = rooms.associate { it.label to it.id }
        val evidences = photos.mapIndexed { index, photo ->
            LocalEvidence(
                id = photo.id, inspectionId = inspectionId, roomId = roomIds.getValue(roomLabel(photo.item)),
                fileName = "${photo.id}.bin", mime = photo.item.mime, size = photo.size, sha256 = photo.sha256,
                sequence = index + 1, capturedAtDevice = now, origin = "migrated-queue", shotCategory = null,
                latitude = null, longitude = null, accuracyM = null, locationStatus = LocationStatus.UNAVAILABLE.name,
            )
        }
        db.queueImportDao().commit(property, tenancy, inspection, rooms, evidences)
    }

    private fun writeMarker(marker: QueueMigrationMarker) {
        fs.createDirectories("$filesDir/vault".toPath())
        val tmp = "${markerPath()}.tmp".toPath()
        fs.write(tmp) { writeUtf8(json.encodeToString(QueueMigrationMarker.serializer(), marker)) }
        fs.atomicMove(tmp, markerPath().toPath())
    }
}

private fun roomLabel(item: QueueItem): String =
    item.roomKey.trim().take(MAX_ROOM_LABEL).ifBlank { IMPORTED_PHOTOS_LABEL }

private fun evidenceId(key: String, index: Int, item: QueueItem): String = "ev_" + stableId("$key:$index:${item.localId}")

// Same shape as newLocalId, but repeatable.
private fun stableId(seed: String): String = seed.encodeUtf8().sha256().hex().take(12)
