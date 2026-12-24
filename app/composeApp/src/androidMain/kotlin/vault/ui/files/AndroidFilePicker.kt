package vault.ui.files

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.ActivityResultLauncher
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import vault.api.AppContext
import vault.api.appFilesDir
import vault.local.newLocalId

private const val COPY_BUFFER_BYTES = 65_536

// The system document picker. One instance serves the whole process, so
// a recreated Activity still delivers the answer to who asked.
class AndroidFilePicker : LocalFilePicker {
    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private var waiting: CancellableContinuation<Uri?>? = null

    fun attach(launcher: ActivityResultLauncher<Array<String>>) {
        this.launcher = launcher
    }

    fun detach(launcher: ActivityResultLauncher<Array<String>>) {
        if (this.launcher === launcher) this.launcher = null
    }

    fun onResult(uri: Uri?) {
        waiting?.let {
            waiting = null
            if (it.isActive) it.resume(uri)
        }
    }

    override suspend fun pick(mime: String, maxBytes: Long): PickedLocalFile? {
        val picker = launcher ?: throw IOException("file picker unavailable")
        val uri = suspendCancellableCoroutine<Uri?> { continuation ->
            waiting?.cancel()
            waiting = continuation
            continuation.invokeOnCancellation { if (waiting === continuation) waiting = null }
            try {
                picker.launch(arrayOf(mime))
            } catch (e: Exception) {
                waiting = null
                continuation.resumeWith(Result.failure(e))
            }
        } ?: return null
        return withContext(Dispatchers.IO) { copy(uri, maxBytes) }
    }

    private fun copy(uri: Uri, maxBytes: Long): PickedLocalFile {
        val resolver = AppContext.app.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "documento"
        val folder = File(appFilesDir(), "vault/picked").apply { mkdirs() }
        val target = File(folder, "${newLocalId("document")}.bin")
        try {
            val input = resolver.openInputStream(uri) ?: throw IOException("unreadable document")
            input.use { source ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    var size = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        size += read
                        require(size <= maxBytes) { "file too large" }
                        output.write(buffer, 0, read)
                    }
                    require(size > 0) { "empty file" }
                }
            }
            return PickedLocalFile(target.absolutePath, name)
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }
}
