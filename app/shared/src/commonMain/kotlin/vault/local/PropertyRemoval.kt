package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import vault.local.db.PropertyArchiveOutcome
import vault.local.db.PropertyDeleteOutcome
import vault.local.db.PropertyEligibility
import vault.local.db.PropertyRestoreOutcome
import vault.local.db.VaultDatabase

// U07 use cases: empty delete vs archive/restore for populated Properties.
// LOCAL_ONLY, no network. Signed Manifest bytes never include visibility,
// so archive/restore keeps hashes and signatures identical. UI confirms
// first (U08); this layer commits first, UI refreshes after. The cover is
// the only file an empty Property owns, so it goes once the row is gone.
class PropertyRemovalRepository(
    private val db: VaultDatabase,
    private val covers: PropertyCovers? = null,
) {
    suspend fun eligibility(propertyId: String): PropertyEligibility? =
        db.propertyRemovalDao().eligibilitySnapshot(propertyId)

    suspend fun deleteEmpty(propertyId: String): PropertyDeleteOutcome = localWrite {
        withContext(NonCancellable + Dispatchers.Default) {
            val outcome = db.propertyRemovalDao().deleteIfEmpty(propertyId)
            if (outcome == PropertyDeleteOutcome.Deleted) cleanAfterCommit { covers?.deleteCover(propertyId) }
            outcome
        }
    }

    // Both rewrite a row that an address edit also rewrites: without the
    // lock, whichever finished last would undo the other.
    suspend fun archive(propertyId: String): PropertyArchiveOutcome =
        localWrite { db.propertyRemovalDao().archive(propertyId) }

    suspend fun restore(propertyId: String): PropertyRestoreOutcome =
        localWrite { db.propertyRemovalDao().restore(propertyId) }
}
