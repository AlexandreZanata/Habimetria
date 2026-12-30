package vault.local

import androidx.room.execSQL
import androidx.room.useWriterConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import vault.local.db.VaultDatabase

// The open database (with its -wal, -shm and .lck companions) is emptied,
// not deleted. The installation signing key stays: it identifies this
// installation, holds nothing about the user, and copies of old Reports
// kept by other people name it as their issuer. On devices it lives in
// Keystore/Keychain; these two files exist on the JVM only.
private const val DATABASE_FILE = "vault.db"
private val SIGNING_KEY_FILES = setOf("seal-key.pk8", "seal-key.pub")

// Leftovers of the retired server journey, next to `vault/`.
private val LEGACY_FOLDERS = listOf("queue", "photos", "picked")
private val LEGACY_EXPORT = Regex("report-.+\\.pdf")

// "Apagar todos os dados deste celular": rows first in one transaction,
// then files. A marker written before the rows lets the next start finish
// the files if the process dies in between. Repeating it is harmless.
class EraseEverything(
    private val db: VaultDatabase,
    private val fs: FileSystem,
    private val filesDir: String,
) {
    private val vault: Path = "$filesDir/vault".toPath()
    private val marker: Path = vault / "erase-started"

    // Throws when a file resists, so the UI never claims a complete erase
    // that did not happen; calling again retries only what is left.
    suspend fun eraseAll() = exclusively {
        fs.createDirectories(vault)
        fs.write(marker) { }
        try {
            eraseRows()
            val left = eraseFiles()
            if (left > 0) throw LocalStoreException("$left items could not be erased")
        } finally {
            // Only a dead process may leave it behind.
            fs.delete(marker, mustExist = false)
        }
    }

    // Finishes an erase whose process died. A database that still has
    // Properties means the commit never happened: nothing was erased, so
    // nothing is erased now either. Without them the rows go again, because
    // names, trusted issuers or free pages may have survived the cut. Files
    // go first here: on a full disk the rows need the space they free.
    internal suspend fun resumeInterrupted() {
        if (!interrupted()) return
        exclusively {
            if (db.eraseDao().propertyCount() == 0) {
                eraseFiles()
                eraseRows()
            }
            fs.delete(marker, mustExist = false)
        }
    }

    internal fun interrupted(): Boolean = fs.exists(marker)

    private suspend fun exclusively(block: suspend () -> Unit) = reportArtifactLock.withLock {
        localWrite { withContext(NonCancellable + Dispatchers.Default) { block() } }
    }

    private suspend fun eraseRows() {
        db.eraseDao().eraseAll()
        compactDatabase()
    }

    // Deleted rows stay readable inside free pages until reused. Best
    // effort: a busy reader only postpones it.
    private suspend fun compactDatabase() {
        try {
            db.useWriterConnection { connection ->
                connection.execSQL("VACUUM")
                connection.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The rows are gone either way.
        }
    }

    // Returns how many entries could not be deleted.
    private fun eraseFiles(): Int {
        val root = filesDir.toPath()
        val inside = fs.listOrNull(vault).orEmpty().filterNot { it == marker || kept(it.name) }
        val exports = fs.listOrNull(root).orEmpty().filter { LEGACY_EXPORT.matches(it.name) }
        return (inside + exports + LEGACY_FOLDERS.map { root / it })
            .count { path -> !cleanAfterCommit { fs.deleteRecursively(path) } }
    }

    private fun kept(name: String): Boolean = name.startsWith(DATABASE_FILE) || name in SIGNING_KEY_FILES
}
