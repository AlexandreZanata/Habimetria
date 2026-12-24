package vault.local

import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.db.VaultDatabase
import vault.queue.CaptureStore

// A photo whose row exists but whose original file is gone.
data class MissingPhoto(val evidenceId: String, val inspectionId: String)

data class SessionStartup(
    val migration: QueueMigrationReport?,
    val reconcile: ReconcileReport,
    // Corrupt-queue failures land here instead of crashing startup or
    // silently skipping photos. The UI must surface this string.
    val migrationError: String? = null,
    // Each one blocks the seal of its Inspection until it is removed.
    val missingPhotos: List<MissingPhoto> = emptyList(),
)

// Copies of files the user picked or imported. Earlier Android versions
// wrote them one level higher, so both folders may hold leftovers.
internal val PICKED_FOLDERS = listOf("picked", "vault/picked")
internal val TEMPORARY_FOLDERS = PICKED_FOLDERS + "vault/imports"

// Startup: finish an interrupted erase, drop picked copies no screen can
// still be using, import any legacy queue, then reconcile files against
// rows. Works with the API stopped and networking blocked.
internal class StartupChecks(
    private val db: VaultDatabase,
    private val fs: FileSystem,
    private val filesDir: String,
    private val originals: OriginalStore,
    private val derivatives: DerivativeStore,
    private val erase: EraseEverything,
) {
    suspend fun run(): SessionStartup {
        erase.resumeInterrupted()
        PICKED_FOLDERS.forEach { folder -> cleanAfterCommit { fs.deleteRecursively("$filesDir/$folder".toPath()) } }
        var migrationError: String? = null
        val migration = try {
            importQueue()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            migrationError = (e.message ?: "queue import failed").take(200)
            null
        }
        val reconcile = originals.reconcile(db)
        return SessionStartup(migration, reconcile, migrationError, missingPhotos(reconcile.missingFiles))
    }

    // Strict read: a corrupt queue throws here instead of looking empty.
    private suspend fun importQueue(): QueueMigrationReport? {
        val queue = CaptureStore(fs, "$filesDir/queue")
        if (queue.loadStrict().isEmpty()) return null
        return QueueMigration(fs, filesDir).migrate(queue, db, originals, derivatives)
    }

    private suspend fun missingPhotos(evidenceIds: List<String>): List<MissingPhoto> =
        evidenceIds.mapNotNull { id -> db.evidenceDao().get(id)?.let { MissingPhoto(id, it.inspectionId) } }
}
