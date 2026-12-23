package vault.local

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.LocalManifest
import vault.local.db.LocalReport
import vault.local.db.VaultDatabase

sealed interface ReportDeleteOutcome {
    data object Deleted : ReportDeleteOutcome
    data object Missing : ReportDeleteOutcome
}

class ReportGenerator(
    private val db: VaultDatabase,
    private val filesDir: String,
    private val originals: OriginalStore,
    private val derivatives: DerivativeStore,
    private val signer: InstallationSigner,
    private val fs: FileSystem = FileSystem.SYSTEM,
    private val freeSpace: FreeSpace = FreeSpace { null },
) {
    private val artifacts = ReportArtifacts(filesDir, fs)
    private val keys = SignerMaterial(filesDir, fs)
    private val sources = ReportSources(originals, fs)
    fun reportsDir(): String = artifacts.directory()
    fun pdfPath(reportId: String): String = artifacts.pdf(reportId)
    fun receiptPath(reportId: String): String = artifacts.receipt(reportId)
    suspend fun existingReport(manifestId: String): LocalReport? = db.reportDao().getByManifest(manifestId)
    suspend fun latestReady(inspectionId: String): LocalReport? = db.reportDao().latestReady(inspectionId)
    suspend fun versions(manifestId: String): List<LocalReport> = db.reportDao().listForManifest(manifestId)
    suspend fun manifestFor(inspectionId: String) = db.manifestDao().getByInspection(inspectionId)
    suspend fun reportById(reportId: String) = db.reportDao().get(reportId)

    suspend fun exportPackage(reportId: String): String = lock.withLock {
        require(verify(reportId).allOk()) { "report verification failed" }
        PackageExporter(db, filesDir, originals, signer, fs).export(reportId)
    }

    suspend fun exportZip(reportId: String): String = lock.withLock {
        require(verify(reportId).allOk()) { "report verification failed" }
        val dir = PackageExporter(db, filesDir, originals, signer, fs).export(reportId)
        val destination = "$filesDir/vault/packages/$reportId.zip"
        val staged = "$destination.checked"
        try {
            packageZip(dir, staged, fs)
            val imported = importPackageZip(staged, filesDir, fs)
            try { require(PackageVerifier(signer, fs).verify(imported).accepted()) { "exported ZIP verification failed" } }
            finally { fs.deleteRecursively(imported.toPath()) }
            fs.atomicMove(staged.toPath(), destination.toPath())
            destination
        } catch (e: Exception) { fs.delete(staged.toPath(), mustExist = false); throw e }
        // The folder repeats every original that the ZIP already carries.
        finally { cleanAfterCommit { fs.deleteRecursively(dir.toPath()) } }
    }

    // Explicit removal deletes this artifact; later generation has a new ID.
    // Neither originals nor the immutable Manifest is rewritten.
    suspend fun deleteReport(reportId: String): ReportDeleteOutcome = lock.withLock {
        db.reportDao().get(reportId) ?: return@withLock ReportDeleteOutcome.Missing
        withContext(NonCancellable) {
            db.reportDao().deleteById(reportId)
            ReportRemoval(filesDir, fs).deleteFiles(reportId)
        }
        ReportDeleteOutcome.Deleted
    }

    suspend fun generate(
        inspectionId: String,
        renderer: PlanRenderer,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
        newVersion: Boolean = false,
    ): LocalReport = lock.withLock {
        val manifest = manifestFor(inspectionId) ?: throw LocalValidationException("seal the inspection first")
        val prior = existingReport(manifest.id)
        val existing = if (newVersion && prior?.status == REPORT_READY) null else prior
        if (existing?.status == REPORT_READY) {
            if (!verify(existing.id).allOk()) throw AlteredReportException()
            return@withLock existing
        }
        // Checked first: the receipt needs the key that sealed, and a retry
        // can never bring a lost one back.
        if (manifest.signerKeyId != signer.keyId) throw SigningKeyLostException()
        val publicKey = keys.key(manifest.signerKeyId, signer)
        require(LocalSealer(db, originals, signer, fs).verifyManifest(manifest, publicKey)) { "invalid manifest signature" }
        val snapshot = manifestSnapshot(manifest)
        snapshot.details.responsibilityDocument?.let { ResponsibilityDocuments(filesDir, fs).verified(it) }
        freeSpace.requireRoomForPdf(snapshot.evidences.map { it.size })
        val report = existing?.copy(status = REPORT_RENDERING) ?: LocalReport(
            id = newLocalId("rep"), inspectionId = inspectionId, manifestId = manifest.id,
            manifestSha256 = manifest.canonicalSha256, status = REPORT_RENDERING,
            pdfSha256 = null, pdfFileName = null, receiptSignature = null,
            signerKeyId = signer.keyId, algorithm = SEAL_ALGORITHM,
            hardwareBacked = signer.hardwareBacked, createdAtDevice = deviceNowIso(), completedAtDevice = null, versionNumber = (versions(manifest.id).maxOfOrNull { it.versionNumber } ?: 0) + 1,
        )
        val context = currentCoroutineContext()
        val stopped = { isCancelled() || !context.isActive }
        try {
            if (existing == null) db.reportDao().insert(report) else db.reportDao().update(report)
            val rows = snapshot.evidences.associateBy { it.id }
            val dimensions = rows.mapValues { (_, evidence) ->
                if (stopped()) throw RenderCancelledException()
                val actual = sources.metadata(evidence)
                snapshot.photoDisplays[evidence.id]?.let { require(it == actual) { "display metadata mismatch" } }
                actual.dimensions()
            }
            val model = buildPdfModel(report.id, snapshot.address, snapshot,
                manifest.id, manifest.canonicalSha256, manifest.signerKeyId) { roomId ->
                snapshotCoverage(snapshot, snapshot.rooms.first { it.id == roomId })
            }
            val pages = paginateModel(model, renderer) { dimensions.getValue(it) }
            val bytes = renderer.render(pages, { id -> sources.photo(rows.getValue(id)) }, onProgress, stopped)
            if (stopped()) throw RenderCancelledException()
            require(bytes.isNotEmpty() && bytes.size <= MAX_ORIGINAL_BYTES) { "invalid PDF output size" }
            artifacts.publish(pdfPath(report.id), bytes)
            val hash = artifacts.hash(pdfPath(report.id))
            val receipt = receiptBytes(report.id, manifest.id, manifest.canonicalSha256, hash, signer.keyId)
            val signature = signer.sign(receipt).toByteString().hex()
            artifacts.publish(receiptPath(report.id),
                ("{\"receipt\":" + receipt.decodeToString() + ",\"signature\":" + quote(signature) + "}").encodeToByteArray())
            val ready = report.copy(status = REPORT_READY, pdfSha256 = hash,
                pdfFileName = "${report.id}.pdf", receiptSignature = signature, completedAtDevice = deviceNowIso())
            ReportDeclarations(db, filesDir, signer, fs).apply { initialize(ready); check(ready) }
            require(artifacts.receiptValid(ready, signer, publicKey)) { "final receipt verification failed" }
            // Recheck source bytes after drawing before announcing final success.
            snapshot.evidences.forEach { sources.original(it) }
            snapshot.details.responsibilityDocument?.let { ResponsibilityDocuments(filesDir, fs).verified(it) }
            withContext(NonCancellable) { db.reportDao().update(ready) }
            ready
        } catch (e: Throwable) {
            // Running out of memory is an Error, and it must not leave the
            // row in RENDERING or take the app down right after sealing.
            markFailed(report, e)
            throw if (e is Exception) e else RenderingErrorException(e)
        }
    }

    // A cancelled caller cannot suspend any more, so this ignores it. When
    // the write also fails the original cause is still the one reported.
    private suspend fun markFailed(report: LocalReport, cause: Throwable) = withContext(NonCancellable) {
        try { db.reportDao().update(report.copy(status = REPORT_FAILED)) }
        catch (e: Exception) { cause.addSuppressed(e) }
    }

    suspend fun verify(reportId: String): ReportVerification {
        val report = db.reportDao().get(reportId) ?: throw LocalValidationException("report not found")
        val manifest = db.manifestDao().get(report.manifestId) ?: return ReportVerification(false, false, false, false, false)
        val manifestOk = manifestIntact(report, manifest)
        val pdfIntact = holds { artifacts.hash(pdfPath(report.id)) == report.pdfSha256 }
        val receiptOk = manifestOk && receiptIntact(report)
        val originalsIntact = holds {
            require(manifestOk)
            val snapshot = manifestSnapshot(manifest)
            snapshot.evidences.forEach { sources.original(it) }
            snapshot.details.responsibilityDocument?.let { ResponsibilityDocuments(filesDir, fs).verified(it) }
            true
        }
        return ReportVerification(pdfIntact, manifestOk, receiptOk, originalsIntact, declarationsIntact(report))
    }

    // The signed records alone, for a caller that measures the PDF itself.
    // No PDF or photo is loaded, so it is cheap enough to run unattended.
    internal suspend fun recordsIntact(reportId: String): Boolean {
        val report = db.reportDao().get(reportId) ?: return false
        val manifest = db.manifestDao().get(report.manifestId) ?: return false
        return manifestIntact(report, manifest) && receiptIntact(report) && declarationsIntact(report)
    }

    private fun manifestIntact(report: LocalReport, manifest: LocalManifest): Boolean = holds {
        report.manifestSha256 == manifest.canonicalSha256 && LocalSealer(db, originals, signer, fs)
            .verifyManifest(manifest, keys.key(manifest.signerKeyId, signer))
    }

    private fun receiptIntact(report: LocalReport): Boolean =
        holds { artifacts.receiptValid(report, signer, keys.key(report.signerKeyId, signer)) }

    private fun declarationsIntact(report: LocalReport): Boolean = holds {
        if (artifacts.receiptVersion(report.id) >= 2) ReportDeclarations(db, filesDir, signer, fs).check(report)
        true
    }

    // Only a failed check means altered. Running out of memory says nothing
    // about the files and must never be shown as tampering.
    private inline fun holds(check: () -> Boolean): Boolean =
        try { check() } catch (_: Exception) { false } catch (e: Throwable) { throw RenderingErrorException(e) }

    private companion object { val lock = reportArtifactLock }
}
