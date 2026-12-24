package vault.local

import vault.local.db.LocalEvidence
import vault.local.db.VaultDatabase

// Findings hang from a photo, so both are reached through one facade.
interface EvidenceOperations : FindingOperations {
    suspend fun recordEvidence(
        inspectionId: String,
        roomId: String?,
        fileName: String,
        mime: String,
        size: Long,
        sha256: String,
        origin: String = "capture",
        shotCategory: ShotCategory? = null,
        capturedAtDevice: String = deviceNowIso(),
        evidenceId: String = newLocalId("ev"),
        location: LocationClaim? = null,
        exif: ExifGps? = null,
        deviceUtcOffsetMinutes: Int? = null,
        exifOrientation: Int? = null,
    ): LocalEvidence

    suspend fun deleteEvidence(evidenceId: String)

    suspend fun evidencesFor(inspectionId: String): List<LocalEvidence>

    suspend fun evidencesForRoom(roomId: String): List<LocalEvidence>

    suspend fun setDisplayRotation(evidenceId: String, degrees: Int): LocalEvidence
}

internal class LocalEvidences(private val db: VaultDatabase) :
    EvidenceOperations,
    FindingOperations by LocalFindings(db) {
    private val guard = LocalWriteGuard(db)

    override suspend fun recordEvidence(
        inspectionId: String,
        roomId: String?,
        fileName: String,
        mime: String,
        size: Long,
        sha256: String,
        origin: String,
        shotCategory: ShotCategory?,
        capturedAtDevice: String,
        evidenceId: String,
        location: LocationClaim?,
        exif: ExifGps?,
        deviceUtcOffsetMinutes: Int?,
        exifOrientation: Int?,
    ): LocalEvidence = localWrite {
        guard.requireDraft(inspectionId)
        if (roomId != null && guard.requireRoom(roomId).inspectionId != inspectionId) {
            throw LocalValidationException("room belongs to another inspection")
        }
        if (fileName.isBlank()) throw LocalValidationException("fileName required")
        if (size <= 0) throw LocalValidationException("size must be positive")
        location?.validate()
        require(deviceUtcOffsetMinutes == null || deviceUtcOffsetMinutes in -840..840)
        require(exifOrientation == null || exifOrientation in 1..8)
        return@localWrite db.evidenceDao().insertSequenced(inspectionId) { sequence ->
            LocalEvidence(
                id = evidenceId, inspectionId = inspectionId, roomId = roomId,
                fileName = fileName, mime = mime, size = size, sha256 = sha256,
                sequence = sequence, capturedAtDevice = capturedAtDevice, origin = origin,
                shotCategory = shotCategory?.name,
                latitude = location?.latitude, longitude = location?.longitude,
                accuracyM = location?.accuracyM,
                locationStatus = location?.status?.name ?: LocationStatus.UNAVAILABLE.name,
                fixAgeMs = location?.fixAgeMs,
                provider = location?.provider,
                accuracyLevel = location?.accuracyLevel,
                isMocked = location?.isMocked == true,
                exifLatitude = exif?.latitude,
                exifLongitude = exif?.longitude,
                mockSignal = location?.mockSignal, fixTimeDevice = location?.fixTimeDevice,
                deviceUtcOffsetMinutes = deviceUtcOffsetMinutes, exifOrientation = exifOrientation,
            )
        }
    }

    // Deleting one photo removes its findings first (FK has no cascade),
    // then the row, in one transaction. Files go through LocalSession so DB and disk stay
    // bound. Frozen when sealed, like every other edit.

    override suspend fun deleteEvidence(evidenceId: String) = localWrite {
        val evidence = db.evidenceDao().get(evidenceId)
            ?: throw LocalValidationException("evidence not found")
        guard.requireDraft(evidence.inspectionId)
        db.evidenceDao().deleteWithFindings(evidenceId)
    }

    // Reads: resume navigation after process death.

    override suspend fun evidencesFor(inspectionId: String): List<LocalEvidence> =
        db.evidenceDao().listForInspection(inspectionId)

    override suspend fun evidencesForRoom(roomId: String): List<LocalEvidence> =
        db.evidenceDao().listForRoom(roomId)

    // Manual display correction: DRAFT-only quarter turn. Original bytes
    // and hashes never change; only the display rotation metadata does.
    // The sealed Manifest freezes the chosen value.
    override suspend fun setDisplayRotation(evidenceId: String, degrees: Int): LocalEvidence = localWrite {
        requireDisplayRotation(degrees)
        val evidence = db.evidenceDao().get(evidenceId)
            ?: throw LocalValidationException("evidence not found")
        guard.requireDraft(evidence.inspectionId)
        val updated = evidence.copy(displayRotation = degrees)
        db.evidenceDao().update(updated)
        return@localWrite updated
    }
}
