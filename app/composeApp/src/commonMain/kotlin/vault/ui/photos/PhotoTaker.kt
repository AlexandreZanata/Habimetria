package vault.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.local.CaptureTarget
import vault.local.ShotCategory
import vault.ui.AppContainer
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog

// Opens the camera for any screen. The first photo ever is preceded by
// one explanation about location; no answer to it stops the photo. The
// result arrives in container.capture.state.
@Stable
class PhotoTaker internal constructor(
    private val container: AppContainer,
    private val explaining: MutableState<CaptureRequest?>,
    private val state: State<CaptureState>,
) {
    // One photo at a time, whoever asked for it.
    val busy: Boolean get() = state.value is CaptureState.Taking

    fun take(request: CaptureRequest) {
        if (busy) return
        if (container.location.isGranted()) return container.capture.capture(request)
        container.scope.launch {
            val asked = withContext(Dispatchers.Default) { container.locationPrompt.alreadyAsked() }
            if (asked) container.capture.capture(request) else explaining.value = request
        }
    }

    // Runs in the process scope: the permission question may rotate the
    // screen away, and the photo that was asked for must still happen.
    internal fun answer(allow: Boolean) {
        val request = explaining.value ?: return
        explaining.value = null
        container.scope.launch {
            try {
                withContext(Dispatchers.Default) { container.locationPrompt.markAsked() }
                if (allow) container.location.request()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Location is optional; the photo is not.
            }
            container.capture.capture(request)
        }
    }
}

@Composable
fun rememberPhotoTaker(container: AppContainer): PhotoTaker {
    val explaining = rememberSaveable(stateSaver = requestSaver) { mutableStateOf<CaptureRequest?>(null) }
    val state = container.capture.state.collectAsState()
    val taker = remember(container, explaining, state) { PhotoTaker(container, explaining, state) }
    if (explaining.value != null) {
        ConfirmDialog(
            title = PhotosStrings.locationTitle,
            confirmLabel = PhotosStrings.allowLocation,
            dismissLabel = PhotosStrings.notNow,
            onConfirm = { taker.answer(allow = true) },
            onDismiss = { taker.answer(allow = false) },
        ) { BodyText(PhotosStrings.locationBody) }
    }
    return taker
}

private val requestSaver = listSaver<CaptureRequest?, String>(
    save = { request ->
        if (request == null) {
            emptyList()
        } else {
            with(request) { listOf(target.name, ownerId, roomId.orEmpty(), category?.name.orEmpty(), problem.toString()) }
        }
    },
    restore = { (target, owner, room, category, problem) ->
        CaptureRequest(
            CaptureTarget.valueOf(target), owner, room.ifEmpty { null }, ShotCategory.parse(category), problem.toBoolean(),
        )
    },
)
