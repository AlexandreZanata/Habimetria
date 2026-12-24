package vault.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import vault.local.db.LocalManifest
import vault.local.db.LocalReport

enum class FinishStage { CHECKING, SEALING, RENDERING }

sealed interface FinishOutcome {
    data class Completed(val report: LocalReport) : FinishOutcome

    // The Inspection is concluded; only the PDF is missing.
    data class SealedWithoutPdf(val manifest: LocalManifest, val cause: Throwable) : FinishOutcome
    data class Blocked(val reasons: List<String>, val eligibility: SealEligibility? = null) : FinishOutcome
}

// Seals, then generates the PDF, strictly in this order and safe to call
// again after any interruption: the same Manifest and Report row are reused.
// Both parts are lazy because they open the platform key store, which is slow
// and may fail: that belongs to the background job, not to app start.
class InspectionFinisher(sealer: Lazy<LocalSealer>, reports: Lazy<ReportGenerator>) {
    constructor(sealer: LocalSealer, reports: ReportGenerator) : this(lazyOf(sealer), lazyOf(reports))

    private val sealer by sealer
    private val reports by reports

    suspend fun finish(
        inspectionId: String,
        renderer: PlanRenderer,
        onStage: (FinishStage) -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): FinishOutcome {
        onStage(FinishStage.CHECKING)
        val manifest = try {
            when (val sealed = sealer.seal(inspectionId) { onStage(FinishStage.SEALING) }) {
                is SealOutcome.Sealed -> sealed.manifest
                is SealOutcome.AlreadySealed -> sealed.manifest
            }
        } catch (e: SealBlockedException) {
            return FinishOutcome.Blocked(e.reasons, e.eligibility)
        }
        return render(manifest, renderer, newVersion = false, onStage, onProgress)
    }

    // Retries the PDF of a concluded Inspection. `newVersion` is the explicit
    // choice to issue another one while a valid Report exists.
    suspend fun generate(
        inspectionId: String,
        renderer: PlanRenderer,
        newVersion: Boolean = false,
        onStage: (FinishStage) -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): FinishOutcome {
        val manifest = sealer.manifestFor(inspectionId) ?: return FinishOutcome.Blocked(listOf(SEAL_REQUIRED))
        return render(manifest, renderer, newVersion, onStage, onProgress)
    }

    private suspend fun render(
        manifest: LocalManifest,
        renderer: PlanRenderer,
        newVersion: Boolean,
        onStage: (FinishStage) -> Unit,
        onProgress: (done: Int, total: Int) -> Unit,
    ): FinishOutcome {
        onStage(FinishStage.RENDERING)
        currentCoroutineContext().ensureActive()
        return try {
            val valid = if (newVersion) null else validReport(manifest.inspectionId)
            FinishOutcome.Completed(valid ?: reports.generate(manifest.inspectionId, renderer, onProgress, newVersion = newVersion))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A renderer that noticed the cancellation reports it as its own
            // failure; the caller must see a cancellation.
            currentCoroutineContext().ensureActive()
            FinishOutcome.SealedWithoutPdf(manifest, e)
        }
    }

    // An older valid Report wins over a newer failed attempt.
    private suspend fun validReport(inspectionId: String): LocalReport? =
        reports.latestReady(inspectionId)?.takeIf { reports.verify(it.id).allOk() }
}
