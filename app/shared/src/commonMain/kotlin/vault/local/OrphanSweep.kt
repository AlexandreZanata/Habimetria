package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import vault.local.db.VaultDatabase
import kotlin.time.Clock

private const val ORPHAN_AGE_MS = 24L * 60 * 60 * 1000

private val ORIGINAL_FILE = Regex("(.+)\\.bin(\\.tmp)?")
private val DERIVATIVE_FILE = Regex("(.+)_(?:thumb|preview)\\.jpg(\\.tmp)?")

// Deletes files whose row is gone: leftovers of a removal or a capture cut
// short by a crash. A wrong sweep destroys evidence while a missed file
// only wastes space, so anything recent, unrecognized or still pending
// stays. Originals are written before their row, which is why age counts.
//
// Never part of startup itself: the caller resolves pending captures first
// and skips the sweep when the legacy queue import failed.
class OrphanSweep(
    private val db: VaultDatabase,
    private val fs: FileSystem,
    private val filesDir: String,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    // Returns how many files or folders were removed.
    suspend fun sweep(pendingPaths: Set<String> = emptySet()): Int = reportArtifactLock.withLock {
        localWrite { withContext(Dispatchers.Default) { sweepLocked(pendingPaths.map { it.toPath() }) } }
    }

    private suspend fun sweepLocked(pending: List<Path>): Int {
        val owners = db.storedFileOwnersDao()
        val photos = owners.photoIds().toSet() + pending.map { it.name.substringBefore('.') }
        val reports = owners.reportIds().toSet()
        val properties = owners.propertyIds().toSet()
        val documents = attachedDocuments()

        var removed = 0
        removed += clear("vault/originals", pending) { ORIGINAL_FILE.ownedBy(photos, it) }
        removed += clear("vault/derivatives", pending) { DERIVATIVE_FILE.ownedBy(photos, it) }
        for (folder in REPORT_FOLDERS) removed += clear("vault/$folder", pending) { reportIdOf(it) in reports }
        removed += clear("vault/responsibility", pending) { ORIGINAL_FILE.ownedBy(documents, it) }
        removed += clear("vault/property_covers", pending) { ORIGINAL_FILE.ownedBy(properties, it) }
        // Private copies of files the user picked or imported: no row owns them.
        for (folder in TEMPORARY_FOLDERS) removed += clear(folder, pending) { false }
        return removed
    }

    // Attachments are referenced from inside the report details, not by a
    // column, so each file is looked up by its own id.
    private suspend fun attachedDocuments(): Set<String> {
        val attached = mutableSetOf<String>()
        for (path in entries("vault/responsibility")) {
            val id = path.name.substringBefore('.')
            if (db.inspectionRemovalDao().documentUses(id) > 0) attached += id
        }
        return attached
    }

    private fun clear(folder: String, pending: List<Path>, owned: (String) -> Boolean): Int = entries(folder)
        .filterNot { path -> owned(path.name) || pending.any { it == path || it.isInside(path) } }
        .filter(::settled)
        .count { path -> cleanAfterCommit { fs.deleteRecursively(path) } }

    private fun entries(folder: String): List<Path> = fs.listOrNull("$filesDir/$folder".toPath()).orEmpty()

    // Unknown age counts as recent.
    private fun settled(path: Path): Boolean {
        val changed = fs.metadataOrNull(path)?.lastModifiedAtMillis ?: return false
        return clock() - changed > ORPHAN_AGE_MS
    }
}

// A name outside the known pattern is not ours to judge: it stays.
private fun Regex.ownedBy(ids: Set<String>, fileName: String): Boolean {
    val id = matchEntire(fileName)?.groupValues?.get(1) ?: return true
    return id in ids
}

private fun Path.isInside(folder: Path): Boolean = generateSequence(parent) { it.parent }.any { it == folder }
