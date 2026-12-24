package vault.ui.property

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import vault.ui.AppContainer

// What was typed about a new problem and not saved yet.
internal data class OccurrenceDraft(val title: String = "", val details: String = "") {
    val isBlank: Boolean get() = title.isBlank() && details.isBlank()

    // The title is one line, so the first line break ends it.
    fun encoded(): String = "$title\n$details"

    companion object {
        fun decoded(text: String) = OccurrenceDraft(text.substringBefore('\n'), text.substringAfter('\n', ""))
    }
}

private val draftLock = Mutex()

// One unfinished text per Property, in a private file: the saved state of a
// screen ends when it leaves the stack, and this text must not.
internal class OccurrenceDrafts(filesDir: String, private val fs: FileSystem = FileSystem.SYSTEM) {
    private val folder: Path = "$filesDir/vault/occurrence_drafts".toPath()

    private fun file(propertyId: String) = folder / "$propertyId.txt"

    suspend fun load(propertyId: String): OccurrenceDraft = draftLock.withLock {
        val file = file(propertyId)
        if (fs.exists(file)) OccurrenceDraft.decoded(fs.read(file) { readUtf8() }) else OccurrenceDraft()
    }

    suspend fun save(propertyId: String, draft: OccurrenceDraft) = draftLock.withLock {
        // A newer text may already be waiting for the lock.
        currentCoroutineContext().ensureActive()
        val target = file(propertyId)
        if (draft.isBlank) return@withLock fs.delete(target, mustExist = false)
        fs.createDirectories(folder)
        val temporary = folder / "$propertyId.tmp"
        fs.write(temporary) { writeUtf8(draft.encoded()) }
        fs.atomicMove(temporary, target)
    }
}

internal fun AppContainer.occurrenceDrafts() = OccurrenceDrafts(session.filesDir)
