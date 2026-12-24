package vault.ui.settings

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.shell.Messenger
import vault.ui.userErrorMessage

// Says what was removed and offers to undo it. The message outlives the
// screen, so the undo runs in the application scope, and a failure there
// has to be told by another message.
internal fun Messenger.showRemoved(container: AppContainer, text: String, undo: suspend () -> Unit, onUndone: () -> Unit) =
    show(text, Strings.undo) {
        container.scope.launch {
            try {
                withContext(Dispatchers.Default) { undo() }
                onUndone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show(userErrorMessage(e))
            }
        }
    }
