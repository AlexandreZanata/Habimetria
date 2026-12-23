package vault.ui.inspection

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import vault.local.db.InspectionDeleteOutcome
import vault.ui.AppContainer

// Removes one Inspection and everything this process still remembers about
// it. Runs in the application scope: the removal may wait for a PDF, and
// rotating the phone meanwhile must not leave the screens of something
// that is gone open. `onDeleted` runs before those screens leave the stack.
internal suspend fun AppContainer.deleteInspection(inspectionId: String, onDeleted: () -> Unit): InspectionDeleteOutcome = scope.async {
    val outcome = withContext(Dispatchers.Default) { session.inspectionRemoval.delete(inspectionId) }
    if (outcome !is InspectionDeleteOutcome.Blocked) {
        finishing.forget(inspectionId)
        onDeleted()
        navigator.forgetInspection(inspectionId)
    }
    outcome
}.await()
