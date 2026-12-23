package vault.ui.verify

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import vault.documents.ZIP_MIME
import vault.local.LocalSession
import vault.local.PackageVerifier
import vault.local.importPackageZip
import vault.ui.AppContainer
import vault.ui.files.LocalFilePicker

internal sealed interface ReceivedState {
    data object Idle : ReceivedState

    // Compared by identity, so an old attempt never ends a newer one.
    class Working : ReceivedState
    data class Done(val fileName: String, val check: ReportCheck) : ReceivedState
    data class Failed(val message: String) : ReceivedState
}

// Picks, imports and verifies one received ZIP. It runs in the process
// scope because the system may recreate the screen while the file picker
// is in front. No copy of the received files outlives the check.
internal class ReceivedReportCheck(
    private val session: LocalSession,
    private val files: LocalFilePicker,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<ReceivedState>(ReceivedState.Idle)
    val state: StateFlow<ReceivedState> = _state.asStateFlow()
    private var job: Job? = null

    fun choose() {
        val before = _state.value
        if (before is ReceivedState.Working) return
        val working = ReceivedState.Working()
        _state.value = working
        job = scope.launch {
            val end = try {
                val picked = files.pick(ZIP_MIME)
                if (picked == null) before else ReceivedState.Done(picked.name, checkAndDiscard(picked.path))
            } catch (e: CancellationException) {
                _state.compareAndSet(working, before)
                throw e
            } catch (e: Exception) {
                ReceivedState.Failed(importFailureText(e))
            }
            _state.compareAndSet(working, end)
        }
    }

    fun clear() {
        job?.cancel()
        _state.value = ReceivedState.Idle
    }

    // Not cancellable: leaving the screen must not separate importing the
    // files from deleting them. The answer is simply dropped.
    private suspend fun checkAndDiscard(zip: String): ReportCheck = withContext(NonCancellable + Dispatchers.Default) {
        var folder: String? = null
        try {
            folder = importPackageZip(zip, session.filesDir)
            packageCheck(PackageVerifier(session.signer).verify(folder))
        } finally {
            discardCopy(zip)
            folder?.let(::discardCopy)
        }
    }
}

// Whatever resists is swept on a later start.
internal fun discardCopy(path: String) {
    try {
        FileSystem.SYSTEM.deleteRecursively(path.toPath())
    } catch (_: IOException) {
        return
    }
}

// One per container, that is, one per process.
private val checks = mutableMapOf<AppContainer, ReceivedReportCheck>()

internal val AppContainer.receivedCheck: ReceivedReportCheck
    get() = checks.getOrPut(this) { ReceivedReportCheck(session, files, scope) }
