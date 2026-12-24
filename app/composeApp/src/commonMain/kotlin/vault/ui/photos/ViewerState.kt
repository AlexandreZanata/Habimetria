package vault.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// What is open over the photo. Kept above the layout, which changes when
// the phone turns, so an open question or a half-written note stays.
@Stable
internal class ViewerState(deleting: Boolean = false, marking: Boolean = false, showDetails: Boolean = false, editing: String? = null) {
    var deleting by mutableStateOf(deleting)
    var marking by mutableStateOf(marking)
    var showDetails by mutableStateOf(showDetails)

    // Finding being edited.
    var editing by mutableStateOf(editing)

    fun closeProblem() {
        marking = false
        editing = null
    }
}

@Composable
internal fun rememberViewerState(): ViewerState = rememberSaveable(
    saver = listSaver<ViewerState, Any>(
        save = { listOf(it.deleting, it.marking, it.showDetails, it.editing.orEmpty()) },
        restore = { ViewerState(it[0] as Boolean, it[1] as Boolean, it[2] as Boolean, (it[3] as String).ifEmpty { null }) },
    ),
) { ViewerState() }
