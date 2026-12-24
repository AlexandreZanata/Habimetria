package vault.ui.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import vault.ui.AppContainer

// Changes the queue in the application scope: rotating the phone right
// after a tap must not lose what the user asked for.
internal suspend fun AppContainer.changeDrive(work: suspend () -> Unit) = scope.async(Dispatchers.Default) { work() }.await()
