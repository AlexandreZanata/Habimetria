package vault.ui.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.documents.PDF_MIME
import vault.local.ResponsibilityDocuments
import vault.ui.AppContainer
import vault.ui.files.PickedLocalFile

private const val MAX_DOCUMENT_BYTES = 10L * 1024 * 1024

// Chooses the ART/RRT PDF and copies it into the Inspection. It runs in the
// process scope because the system picker may close this screen meanwhile.
@Stable
internal class DocumentAttachment(private val container: AppContainer, private val form: ReportForm) {
    var busy by mutableStateOf(false)
        private set
    var problem by mutableStateOf<String?>(null)
        private set

    fun choose() {
        if (busy) return
        busy = true
        problem = null
        container.scope.launch {
            try {
                container.files.pick(PDF_MIME, MAX_DOCUMENT_BYTES)?.let { attach(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                problem = ReportDataStrings.documentProblem(e.message)
            } finally {
                busy = false
            }
        }
    }

    // Text typed while the file is copied is kept: only the document is
    // taken from the stored result.
    private suspend fun attach(picked: PickedLocalFile) = form.save.exclusive {
        val session = container.session
        val stored = withContext(Dispatchers.Default) {
            try {
                ResponsibilityDocuments(session.filesDir).attach(session.db, form.inspectionId, picked.path, picked.name)
            } finally {
                FileSystem.SYSTEM.delete(picked.path.toPath(), mustExist = false)
            }
        }
        stored.responsibilityDocument?.let(form.draft::attach)
        // An earlier refusal to finish may have been about the old file.
        container.finishing.forget(form.inspectionId)
    }
}
