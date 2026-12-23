package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import vault.local.db.VaultDatabase

// A problem noticed later is the user's own note about the Property. It is
// never sealed and belongs to no Report, so it can be removed one by one,
// with its photos. Rows commit first; OrphanSweep retries leftover files.
class OccurrenceRemovalRepository(
    private val db: VaultDatabase,
    private val originals: OriginalStore,
    private val derivatives: DerivativeStore,
) {
    // False when it was already gone.
    suspend fun delete(occurrenceId: String): Boolean = localWrite {
        withContext(NonCancellable + Dispatchers.Default) {
            val photos = db.occurrenceAttachmentDao().listForOccurrence(occurrenceId).map { it.id }
            val deleted = db.occurrenceDao().deleteWithPhotos(occurrenceId) > 0
            if (deleted) photos.forEach { id ->
                cleanAfterCommit { originals.deleteOriginal(id) }
                cleanAfterCommit { derivatives.deleteDerivatives(id) }
            }
            deleted
        }
    }
}
