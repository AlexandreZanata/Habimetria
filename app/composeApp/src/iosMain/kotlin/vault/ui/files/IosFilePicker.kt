package vault.ui.files

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import vault.api.appFilesDir
import vault.local.newLocalId
import kotlin.coroutines.suspendCoroutine

// Files or Photos grant access only to the single item the user chose.
// The native side copies it before releasing access to the original.
interface IosFileSource {
    fun pick(mime: String, maxBytes: Long, targetPath: String, reply: IosPickerReply)
}

class IosPickerReply internal constructor(private val finish: (Result<String?>) -> Unit) {
    fun picked(name: String) = finish(Result.success(name))
    fun cancelled() = finish(Result.success(null))
    fun failed() = finish(Result.failure(IOException("unreadable document")))
    fun tooLarge() = finish(Result.failure(IllegalArgumentException("file too large")))
    fun empty() = finish(Result.failure(IllegalArgumentException("empty file")))
}

class IosFilePicker(private val source: IosFileSource, private val filesDir: String = appFilesDir()) : LocalFilePicker {
    override suspend fun pick(mime: String, maxBytes: Long): PickedLocalFile? {
        require(maxBytes > 0)
        val target = "$filesDir/vault/picked/${newLocalId("document")}.bin".toPath()
        val fs = FileSystem.SYSTEM
        fs.createDirectories(requireNotNull(target.parent))
        var delivered = false
        try {
            // Wait for the provider to release the file even on cancellation.
            val name = withContext(Dispatchers.Main.immediate) {
                suspendCoroutine<String?> { continuation ->
                    source.pick(mime, maxBytes, target.toString(), IosPickerReply(continuation::resumeWith))
                }
            } ?: return null
            require(fs.metadata(target).size in 1..maxBytes) { "file too large" }
            delivered = true
            return PickedLocalFile(target.toString(), name)
        } finally {
            if (!delivered) fs.delete(target, mustExist = false)
        }
    }
}
