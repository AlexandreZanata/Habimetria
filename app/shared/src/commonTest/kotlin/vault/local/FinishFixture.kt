package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalEvidence
import vault.local.db.LocalManifest
import vault.local.db.LocalReport

// A real DRAFT Inspection on disk: SQLite, originals and installation key.
internal class FinishFixture(freeSpace: FreeSpace = FreeSpace { null }) {
    val fs = FileSystem.SYSTEM
    val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("finish")).toString()
    val session = openLocalSession(directory, freeSpace = freeSpace)
    val repository = session.repository
    val finisher = session.finisher

    suspend fun draft(photos: Int = 2, technical: Boolean = false): String {
        val property = repository.createProperty("Rua do Acabamento, 9").id
        val inspection = if (technical) repository.createTechnicalInspection(property)
            else repository.createInspection(repository.createTenancy(property).id)
        val room = repository.addRoom(inspection.id, "Sala")
        repeat(photos) { photo(inspection.id, room.id) }
        return inspection.id
    }

    suspend fun photo(inspectionId: String, roomId: String): String {
        val id = newLocalId("ev")
        val stored = session.originals.storeOriginal(id, pdfTestPhoto())
        repository.recordEvidence(inspectionId, roomId, "$id.bin", "image/jpeg", stored.size, stored.sha256,
            shotCategory = ShotCategory.OVERVIEW, evidenceId = id)
        return id
    }

    suspend fun status(inspectionId: String): String = session.db.inspectionDao().get(inspectionId)!!.status

    suspend fun manifest(inspectionId: String): LocalManifest? = session.db.manifestDao().getByInspection(inspectionId)

    suspend fun reportRows(inspectionId: String): List<LocalReport> =
        manifest(inspectionId)?.let { session.db.reportDao().listForManifest(it.id) }.orEmpty()

    fun close() {
        try { session.close() } finally { fs.deleteRecursively(directory.toPath()) }
    }
}

// A photo row without a file, for limits that must be answered from rows.
internal fun evidenceRow(inspectionId: String, roomId: String?, size: Long, sequence: Int) = LocalEvidence(
    id = "row_$sequence", inspectionId = inspectionId, roomId = roomId, fileName = "row.bin", mime = "image/jpeg",
    size = size, sha256 = "a".repeat(64), sequence = sequence, capturedAtDevice = "2026-12-22T12:00:00Z",
    origin = "camera", shotCategory = null, latitude = null, longitude = null, accuracyM = null, locationStatus = "none",
)

// Reads every planned photo like a real writer, then does what the test asks.
internal class ScriptedRenderer(var onRender: suspend (isCancelled: () -> Boolean) -> Unit = {}) : PlanRenderer {
    var calls = 0
        private set

    override suspend fun render(
        pages: List<RenderPage>,
        loadPhoto: suspend (String) -> ByteArray?,
        onProgress: (Int, Int) -> Unit,
        isCancelled: () -> Boolean,
    ): ByteArray {
        calls++
        pages.forEachIndexed { index, page ->
            page.items.filterIsInstance<PageItem.Photo>().forEach { loadPhoto(it.entry.evidenceId) }
            onProgress(index + 1, pages.size)
        }
        onRender(isCancelled)
        return "%PDF-scripted-$calls".encodeToByteArray()
    }
}
