package vault.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private object DeviceIdentityGate { val mutex = Mutex() }
private const val ID_BYTES = 36L
private const val LABEL_LENGTH = 80

/** Random id of this phone in the list of phones: no secret, nothing of the hardware. */
class DeviceIdentity internal constructor(
    private val fs: FileSystem,
    private val file: Path,
    private val prepareFolder: () -> Unit,
) {
    private val staged = file.parent!! / "${file.name}.pending"

    /** The same id for every entry, so that entering again replaces the row. */
    suspend fun id(): String = stored { read() ?: create() }

    /** For the full erase of the phone. Leaving the account keeps the id. */
    suspend fun erase() = stored {
        fs.delete(file, mustExist = false)
        fs.delete(staged, mustExist = false)
    }

    // The size is checked first: a corrupt file is replaced, never loaded.
    private fun read(): String? {
        if (fs.metadataOrNull(file)?.size != ID_BYTES) return null
        return fs.read(file) { readUtf8() }.takeIf { ID.matches(it) }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun create(): String {
        val id = Uuid.random().toString()
        prepareFolder()
        fs.write(staged) { writeUtf8(id) }
        fs.atomicMove(staged, file)
        return id
    }

    private suspend fun <T> stored(block: () -> T): T = withContext(Dispatchers.Default) {
        DeviceIdentityGate.mutex.withLock {
            try { block() } catch (_: IOException) { throw SessionFailure("storage_unavailable") }
        }
    }
}

/** Maker and model as the server accepts them: one line of 1 to 80 characters. */
internal fun deviceLabel(text: String, platform: String): String {
    val cut = text.filterNot { it.isISOControl() }.trim().take(LABEL_LENGTH)
    // Half of an emoji at the cut is not valid text.
    val whole = if (cut.lastOrNull()?.isHighSurrogate() == true) cut.dropLast(1) else cut
    return whole.trim().ifEmpty { platform }
}
