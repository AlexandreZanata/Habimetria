package vault.ui.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

// Changes whenever the setup sheet stores something. A screen below the
// sheet passes it as `refresh` to its loader to read the DRAFT again.
object InspectionEdits {
    var revision by mutableIntStateOf(0)
        private set

    internal fun changed() {
        revision++
    }
}
