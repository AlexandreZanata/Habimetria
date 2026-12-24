package vault.ui.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// What is open over Review. Only IDs, so a rotation brings it back and a
// record that is gone simply closes it.
@Stable
internal class ReviewUiState {
    var viewingPhoto by mutableStateOf<String?>(null)
    var editingProblem by mutableStateOf<String?>(null)
    var removingProblem by mutableStateOf<String?>(null)
    var deletingPhoto by mutableStateOf<String?>(null)
    var confirming by mutableStateOf(false)
}

@Composable
internal fun rememberReviewUiState(): ReviewUiState = rememberSaveable(saver = saver) { ReviewUiState() }

private val saver = listSaver<ReviewUiState, String>(
    save = {
        listOf(
            it.viewingPhoto.orEmpty(), it.editingProblem.orEmpty(), it.removingProblem.orEmpty(),
            it.deletingPhoto.orEmpty(), it.confirming.toString(),
        )
    },
    restore = { (viewing, editing, removing, deleting, confirming) ->
        ReviewUiState().apply {
            viewingPhoto = viewing.ifEmpty { null }
            editingProblem = editing.ifEmpty { null }
            removingProblem = removing.ifEmpty { null }
            deletingPhoto = deleting.ifEmpty { null }
            this.confirming = confirming.toBoolean()
        }
    },
)
