package vault.ui.capture

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException
import vault.local.CaptureTarget
import vault.local.LocalValidationException
import vault.local.PendingCapture
import vault.local.PendingCaptures
import vault.local.SealedModificationException
import vault.local.ShotCategory
import vault.local.deviceNowIso
import vault.local.newLocalId
import vault.ui.userErrorMessage
import kotlin.coroutines.CoroutineContext

// What the user asked to photograph. `problem` only tells the screen to
// ask for the type afterwards; such a photo has no shot category.
data class CaptureRequest(
    val target: CaptureTarget,
    val ownerId: String,
    val roomId: String? = null,
    val category: ShotCategory? = null,
    val problem: Boolean = false,
)

sealed interface CaptureState {
    data object Idle : CaptureState
    data class Taking(val request: CaptureRequest) : CaptureState
    data class Saved(val request: CaptureRequest, val photoId: String) : CaptureState

    // `unsaved` is a shot that is safe on disk while filing it failed, so
    // nobody has to take it again. It may be older than `request`: the
    // photo asked for now waits until that one is in its Room.
    data class Failed(
        val request: CaptureRequest,
        val message: String,
        val unsaved: CaptureRequest? = null,
    ) : CaptureState {
        val canRetry: Boolean get() = unsaved != null
    }
}

// Runs the camera and the saving in the application scope: rotating the
// phone or leaving the screen never drops a photo already taken.
class CaptureController(
    private val scope: CoroutineScope,
    private val camera: PhotoCapture,
    private val pending: PendingCaptures,
    private val location: LocationAccess,
    private val io: CoroutineContext = Dispatchers.Default,
    private val file: suspend (PendingCapture, ByteArray) -> Unit,
) {
    private class Shot(val request: CaptureRequest, val record: PendingCapture)

    private val _state = MutableStateFlow<CaptureState>(CaptureState.Idle)
    val state: StateFlow<CaptureState> = _state.asStateFlow()

    // Grows with every photo filed. A state may be replaced before a screen
    // sees it; this tells the screen to read its photos again anyway.
    private val _filed = MutableStateFlow(0)
    val filed: StateFlow<Int> = _filed.asStateFlow()
    private var unsaved: Shot? = null

    fun capture(request: CaptureRequest) {
        if (_state.value is CaptureState.Taking) return
        val older = unsaved
        _state.value = CaptureState.Taking(request)
        location.warmUp()
        scope.launch {
            val waiting = older?.let { fileAgain(it, askedFor = request) } as? CaptureState.Failed
            _state.value = if (waiting?.canRetry == true) waiting.copy(message = OLDER_NOT_SAVED) else take(request)
        }
    }

    fun retry() {
        val failed = _state.value as? CaptureState.Failed ?: return
        val shot = unsaved ?: return
        _state.value = CaptureState.Taking(shot.request)
        scope.launch { _state.value = fileAgain(shot, failed.request) }
    }

    // The screen consumed the result; the next one starts clean.
    fun acknowledge() {
        if (_state.value is CaptureState.Taking) return
        unsaved = null
        _state.value = CaptureState.Idle
    }

    private suspend fun take(request: CaptureRequest): CaptureState {
        val record = PendingCapture(
            photoId = newLocalId(if (request.target == CaptureTarget.OCCURRENCE) "att" else "ev"),
            target = request.target,
            ownerId = request.ownerId,
            roomId = request.roomId,
            category = request.category?.name,
            startedAtDevice = deviceNowIso(),
        )
        val shot = Shot(request, record)
        val result = try {
            withContext(io) { pending.begin(record) }
            try {
                camera.capture(pending.photoPath(record.photoId))
            } catch (_: IOException) {
                // The camera may have committed the file before reading it failed.
                if (canRetry(shot)) return keep(shot, request)
                CaptureResult.Failure(CaptureFailure.FAILED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            CaptureResult.Failure(CaptureFailure.FAILED)
        }
        return when (result) {
            is CaptureResult.Photo -> save(shot, result.bytes, request)
            is CaptureResult.Failure -> {
                withContext(io) { pending.finish(record.photoId) }
                captureMessage(result.reason)?.let { CaptureState.Failed(request, it) } ?: CaptureState.Idle
            }
        }
    }

    private suspend fun fileAgain(shot: Shot, askedFor: CaptureRequest): CaptureState {
        val bytes = try {
            withContext(io) { pending.readPhoto(shot.record.photoId) }
        } catch (_: IOException) {
            return keep(shot, askedFor)
        }
        if (bytes != null) return save(shot, bytes, askedFor)
        unsaved = null
        withContext(io) { pending.finish(shot.record.photoId) }
        return lost(askedFor)
    }

    private suspend fun save(shot: Shot, bytes: ByteArray, askedFor: CaptureRequest): CaptureState {
        val failure = withContext(io) {
            try {
                file(shot.record, bytes)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e
            }
        }
        val refused = failure is LocalValidationException || failure is SealedModificationException
        // Trying again cannot change a refusal: the Room or the Inspection
        // is gone or concluded. The next start deals with the file.
        unsaved = null
        return when {
            failure == null -> {
                _filed.value++
                CaptureState.Saved(shot.request, shot.record.photoId)
            }
            refused -> CaptureState.Failed(askedFor, "$NOT_SAVED ${userErrorMessage(failure)}")
            canRetry(shot) -> keep(shot, askedFor)
            else -> lost(askedFor)
        }
    }

    private suspend fun canRetry(shot: Shot): Boolean = withContext(io) {
        try { pending.readPhoto(shot.record.photoId) != null } catch (_: IOException) { true }
    }

    private fun keep(shot: Shot, askedFor: CaptureRequest): CaptureState.Failed {
        unsaved = shot
        return CaptureState.Failed(askedFor, NOT_SAVED_YET, shot.request)
    }

    private fun lost(request: CaptureRequest) =
        CaptureState.Failed(request, captureMessage(CaptureFailure.FAILED).orEmpty())
}

private const val NOT_SAVED = "A foto não foi salva."
private const val NOT_SAVED_YET =
    "A foto foi tirada, mas ainda não foi salva. Confira o espaço livre no celular e tente de novo."
private const val OLDER_NOT_SAVED =
    "A foto anterior ainda não foi salva. Confira o espaço livre no celular e salve-a antes de tirar outra."
