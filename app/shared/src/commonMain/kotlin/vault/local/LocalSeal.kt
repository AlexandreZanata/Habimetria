package vault.local

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import vault.local.db.LocalInspection
import vault.local.db.LocalManifest
import vault.local.db.VaultDatabase

sealed interface SealOutcome {
    data class Sealed(val manifest: LocalManifest) : SealOutcome
    data class AlreadySealed(val manifest: LocalManifest) : SealOutcome
}

// LocalSealer freezes the immutable snapshot: validate originals, bind
// every hash and metadata byte into canonical form, sign, then commit
// manifest + SEALED atomically. Retries return the same snapshot
// (identity = manifest hash); concurrent seals collapse to one row.
class LocalSealer(
    private val db: VaultDatabase,
    private val originals: OriginalStore,
    private val signer: InstallationSigner,
    private val fs: FileSystem = FileSystem.SYSTEM,
) {
    private val assessor = SealAssessor(db, originals, fs)

    suspend fun manifestFor(inspectionId: String): LocalManifest? =
        db.manifestDao().getByInspection(inspectionId)

    // Decodes every original: call it off the main thread.
    suspend fun assess(inspectionId: String): SealEligibility = assessor.assess(inspectionId, openFiles = true)

    // Rows only. An accepted result can still be blocked by a damaged file.
    suspend fun quickAssess(inspectionId: String): SealEligibility = assessor.assess(inspectionId, openFiles = false)

    // Leaving during the check changes nothing. After `onChecked` the freeze
    // runs to the end, so the caller never abandons a half-known seal.
    suspend fun seal(inspectionId: String, onChecked: () -> Unit = {}): SealOutcome = localWrite {
        db.manifestDao().getByInspection(inspectionId)?.let { return@localWrite SealOutcome.AlreadySealed(it) }
        val inspection = db.inspectionDao().get(inspectionId)
            ?: throw LocalValidationException("inspection not found")
        if (inspection.status != STATUS_DRAFT) throw SealBlockedException(listOf(SEAL_NOT_DRAFT))
        val eligibility = assess(inspectionId)
        if (!eligibility.canSeal) throw SealBlockedException(eligibility.reasons, eligibility)
        currentCoroutineContext().ensureActive()
        onChecked()
        withContext(NonCancellable) { freeze(inspection) }
    }

    private suspend fun freeze(inspection: LocalInspection): SealOutcome {
        val inspectionId = inspection.id
        val tenancy = inspection.tenancyId?.let { db.tenancyDao().get(it) }
        val propertyId = inspection.propertyId ?: tenancy?.propertyId ?: throw LocalValidationException("property link missing")
        val property = db.propertyDao().get(propertyId)
            ?: throw LocalValidationException("property not found")
        val rooms = db.roomDao().listForInspection(inspectionId)
        val evidences = db.evidenceDao().listForInspection(inspectionId)
        val findings = rooms.flatMap { db.findingDao().listForRoom(it.id) }
        val details = ReportDetailsRepository(db).get(inspectionId).validate(inspection.kind)
        val sources = ReportSources(originals, fs)
        val sealedAt = deviceNowIso()
        val canonical = canonicalManifestJson(
            ManifestInput(
                propertyId = property.id,
                address = property.address,
                tenancy = tenancy,
                inspection = inspection,
                rooms = rooms,
                evidences = evidences,
                findings = findings,
                sealedAtDevice = sealedAt,
                photoDisplays = evidences.associate { it.id to sources.metadata(it) },
                details = details,
                findingLabels = findings.map { it.preset }.distinct().associateWith { code ->
                    FindingProblemRepository(db).resolveCode(code)?.label ?: code
                },
            ),
        )
        for (evidence in evidences) {
            sources.original(evidence)
        }
        details.responsibilityDocument?.let { ResponsibilityDocuments(originals.filesDir, fs).verified(it) }
        SignerMaterial(originals.filesDir, fs).retain(signer)
        val hash = manifestSha256(canonical)
        val signature = signer.sign(canonical.encodeToByteArray()).toByteString().hex()
        val manifest = LocalManifest(
            id = newLocalId("man"),
            inspectionId = inspectionId,
            formatVersion = MANIFEST_FORMAT_VERSION,
            canonicalSha256 = hash,
            canonicalJson = canonical,
            sealedAtDevice = sealedAt,
            signerKeyId = signer.keyId,
            algorithm = SEAL_ALGORITHM,
            hardwareBacked = signer.hardwareBacked,
            signature = signature,
        )
        manifestSnapshot(manifest) // Validate the frozen shape before terminal commit.
        try {
            val marked = db.manifestDao().commitSeal(manifest, inspectionId, sealedAt)
            if (marked == 0) {
                // Lost race with a concurrent seal: return the winner's row.
                db.manifestDao().getByInspection(inspectionId)?.let { return SealOutcome.AlreadySealed(it) }
            }
        } catch (e: Exception) {
            // Insert aborted on the unique binding: same outcome.
            db.manifestDao().getByInspection(inspectionId)?.let { return SealOutcome.AlreadySealed(it) }
            throw e
        }
        return SealOutcome.Sealed(manifest)
    }

    // Any alteration — canonical byte, Room label, note, GPS value —
    // fails verification. Malformed signatures fail closed (false).
    fun verifyManifest(manifest: LocalManifest, publicKey: ByteArray): Boolean =
        try {
            manifest.algorithm == SEAL_ALGORITHM &&
            keyFingerprint(publicKey) == manifest.signerKeyId &&
            manifestSha256(manifest.canonicalJson) == manifest.canonicalSha256 &&
            signer.verify(
                publicKey,
                manifest.canonicalJson.encodeToByteArray(),
                manifest.signature.decodeHex().toByteArray(),
            )
        } catch (_: Exception) {
            false
        }
}
