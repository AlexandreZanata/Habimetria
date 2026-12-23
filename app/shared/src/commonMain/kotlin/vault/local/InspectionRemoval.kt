package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.InspectionDeleteOutcome
import vault.local.db.InspectionRemovalPlan
import vault.local.db.VaultDatabase

// Inspection removal use cases: DRAFT and SEALED delete through the
// same transactional path, LOCAL_ONLY, no network. Rows commit first;
// files clean up after and never gate the result (OrphanSweep retries).
// A Tenancy left without Inspections goes too; Properties and
// Occurrences survive.
class InspectionRemovalRepository(
    private val db: VaultDatabase,
    private val originals: OriginalStore,
    private val derivatives: DerivativeStore,
    private val filesDir: String,
    private val fs: FileSystem = FileSystem.SYSTEM,
) {
    // Fresh wording snapshot for the dialog (draft vs sealed copy).
    suspend fun eligibility(inspectionId: String): InspectionRemovalPlan =
        db.inspectionRemovalDao().planFor(inspectionId)

    // The Report lock stays outside: the reverse order would hold every
    // draft write until a running PDF finishes. Once both are taken, the
    // confirmed removal runs to the end even if its screen is gone.
    suspend fun delete(inspectionId: String): InspectionDeleteOutcome = reportArtifactLock.withLock {
        localWrite {
            withContext(NonCancellable + Dispatchers.Default) { deleteLocked(inspectionId) }
        }
    }

    private suspend fun deleteLocked(inspectionId: String): InspectionDeleteOutcome {
        val dao = db.inspectionRemovalDao()
        val ready = when (val plan = dao.planFor(inspectionId)) {
            InspectionRemovalPlan.Missing -> return InspectionDeleteOutcome.Missing
            is InspectionRemovalPlan.Blocked -> return InspectionDeleteOutcome.Blocked(plan.reason)
            is InspectionRemovalPlan.Ready -> plan
        }
        val document = attachedDocument(inspectionId)
        val outcome = dao.commitRemoval(inspectionId)
        if (outcome != InspectionDeleteOutcome.Deleted) return outcome
        ready.evidenceIds.forEach { evidenceId ->
            cleanAfterCommit { originals.deleteOriginal(evidenceId) }
            cleanAfterCommit { derivatives.deleteDerivatives(evidenceId) }
        }
        val reports = ReportRemoval(filesDir, fs)
        ready.reportIds.forEach { reports.deleteFiles(it) }
        if (document != null && dao.documentUses(document.id) == 0) {
            val path = ResponsibilityDocuments(filesDir, fs).path(document.id).toPath()
            cleanAfterCommit { fs.delete(path, mustExist = false) }
        }
        return outcome
    }

    // Unreadable details must not make an Inspection undeletable; their
    // attachment is then an orphan like any other.
    private suspend fun attachedDocument(inspectionId: String): ResponsibilityDocument? = try {
        ReportDetailsRepository(db).get(inspectionId).responsibilityDocument
    } catch (_: IllegalArgumentException) {
        null
    }
}
