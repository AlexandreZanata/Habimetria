package vault.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// What is open on the Room screen and which photo was just saved. Only
// IDs, so it survives rotation and the process, and a deleted photo
// simply stops being found.
@Stable
internal class RoomScreenState {
    // The photo whose confirmation, undo and questions are on screen.
    var savedId by mutableStateOf<String?>(null)

    // The photo the list still has to scroll to, once.
    var reveal by mutableStateOf<String?>(null)
    var viewing by mutableStateOf<String?>(null)
    var viewingEntry by mutableStateOf<String?>(null)
    var problemPhoto by mutableStateOf<String?>(null)
        private set
    var problemId by mutableStateOf<String?>(null)
        private set

    fun openProblem(photoId: String, findingId: String?) {
        problemPhoto = photoId
        problemId = findingId
    }

    fun closeProblem() {
        problemPhoto = null
        problemId = null
    }

    // A photo of a problem asks for the type at once; the others only
    // offer it.
    fun onCapture(result: RoomCapture) {
        if (result == RoomCapture.Busy) savedId = null
        if (result !is RoomCapture.Saved) return
        savedId = result.photoId
        reveal = result.photoId
        if (result.askProblem) openProblem(result.photoId, null)
    }

    internal fun save(): List<String> = listOf(savedId, reveal, viewing, viewingEntry, problemPhoto, problemId).map { it.orEmpty() }

    internal fun restore(saved: List<String>) = apply {
        val values = saved.map { it.ifEmpty { null } }
        savedId = values[0]
        reveal = values[1]
        viewing = values[2]
        viewingEntry = values[3]
        problemPhoto = values[4]
        problemId = values[5]
    }
}

@Composable
internal fun rememberRoomScreenState(): RoomScreenState = rememberSaveable(
    saver = listSaver(save = { it.save() }, restore = { RoomScreenState().restore(it) }),
) { RoomScreenState() }
