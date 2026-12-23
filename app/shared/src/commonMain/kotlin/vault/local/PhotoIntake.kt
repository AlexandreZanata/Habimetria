package vault.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import vault.local.db.VaultDatabase

// Outcome of one pending photo found on startup.
data class RecoveredPhoto(val capture: PendingCapture, val roomLabel: String?, val stored: Boolean)

// Files one photo end to end: original first, then the row that owns it,
// then the disposable thumbnails. The same path serves a normal shot and
// one recovered after the process died with the camera open.
class PhotoIntake(
    private val db: VaultDatabase,
    private val evidences: EvidenceOperations,
    private val occurrences: LocalOccurrenceRepository,
    private val originals: OriginalStore,
    private val derivatives: DerivativeStore,
    val pending: PendingCaptures,
) {
    suspend fun store(
        capture: PendingCapture,
        bytes: ByteArray,
        location: LocationClaim?,
        capturedAtDevice: String = deviceNowIso(),
    ) {
        val stored = originals.storeOriginal(capture.photoId, bytes)
        try {
            // A cancellation can arrive after the commit. It would look like
            // a failure here and delete the original of a stored row.
            withContext(NonCancellable) { insertRow(capture, stored, bytes, location, capturedAtDevice) }
        } catch (e: Throwable) {
            // Without its row the original would be an invisible leftover;
            // the pending copy still holds the photo.
            originals.deleteOriginal(capture.photoId)
            throw e
        }
        pending.finish(capture.photoId)
        try {
            derivatives.ensureDerivatives(capture.photoId, bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Views fall back to the original and rebuild thumbnails.
        }
    }

    // Runs once at startup, before any new capture. A photo whose owner
    // was removed is dropped with it; one that can no longer be added to
    // a SEALED inspection is kept on disk and reported.
    suspend fun recover(): List<RecoveredPhoto> = pending.list().mapNotNull { capture ->
        val bytes = pending.readPhoto(capture.photoId)
        if (bytes == null || !isCompleteJpeg(bytes) || !ownerExists(capture)) {
            pending.finish(capture.photoId)
            return@mapNotNull null
        }
        if (alreadyFiled(capture)) {
            pending.finish(capture.photoId)
            return@mapNotNull null
        }
        val label = capture.roomId?.let { db.roomDao().get(it)?.label }
        val stored = try {
            // The process may have died between file and row.
            originals.deleteOriginal(capture.photoId)
            store(capture, bytes, location = null, pending.photoTimeDevice(capture.photoId) ?: capture.startedAtDevice)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        RecoveredPhoto(capture, label, stored)
    }

    private suspend fun insertRow(
        capture: PendingCapture,
        stored: OriginalStore.StoredOriginal,
        bytes: ByteArray,
        location: LocationClaim?,
        capturedAtDevice: String,
    ) {
        val fileName = "${capture.photoId}.bin"
        when (capture.target) {
            CaptureTarget.INSPECTION -> evidences.recordEvidence(
                inspectionId = capture.ownerId,
                roomId = capture.roomId,
                fileName = fileName,
                mime = JPEG_MIME,
                size = stored.size,
                sha256 = stored.sha256,
                shotCategory = capture.category?.let(ShotCategory::parse),
                capturedAtDevice = capturedAtDevice,
                evidenceId = capture.photoId,
                location = location,
                exif = readExifGps(bytes),
                deviceUtcOffsetMinutes = deviceUtcOffsetMinutes(),
                exifOrientation = jpegExifOrientation(bytes),
            )
            CaptureTarget.OCCURRENCE -> occurrences.attachPhoto(
                capture.ownerId, fileName, JPEG_MIME, stored.size, stored.sha256,
                attachmentId = capture.photoId,
            )
        }
    }

    private suspend fun ownerExists(capture: PendingCapture): Boolean = when (capture.target) {
        CaptureTarget.INSPECTION -> db.inspectionDao().get(capture.ownerId) != null &&
            (capture.roomId == null || db.roomDao().get(capture.roomId) != null)
        CaptureTarget.OCCURRENCE -> db.occurrenceDao().get(capture.ownerId) != null
    }

    private suspend fun alreadyFiled(capture: PendingCapture): Boolean = when (capture.target) {
        CaptureTarget.INSPECTION -> db.evidenceDao().get(capture.photoId) != null
        CaptureTarget.OCCURRENCE ->
            db.occurrenceAttachmentDao().listForOccurrence(capture.ownerId).any { it.id == capture.photoId }
    }
}

const val JPEG_MIME = "image/jpeg"
