package vault.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vault.ui.userErrorMessage

// Data a screen reads. After the first success the last value stays on
// screen while it refreshes, so lists never blink back to a skeleton.
@Stable
class Loader<T> {
    var value by mutableStateOf<T?>(null)
        internal set
    var error by mutableStateOf<String?>(null)
        internal set
    internal var revision by mutableIntStateOf(0)

    fun reload() {
        error = null
        revision++
    }
}

// `keys` identify what is being read; `refresh` lists what makes the same
// thing worth reading again, such as a photo that was just saved.
@Composable
fun <T : Any> rememberLoader(vararg keys: Any?, refresh: Any? = null, read: suspend () -> T): Loader<T> {
    val latest by rememberUpdatedState(read)
    val loader = remember(*keys) { Loader<T>() }
    LaunchedEffect(loader, loader.revision, refresh) {
        try {
            loader.value = withContext(Dispatchers.Default) { latest() }
            loader.error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loader.error = userErrorMessage(e)
        }
    }
    return loader
}

// Skeleton, content or an error with retry. A failed refresh keeps the
// content and shows the error above it.
@Composable
fun <T : Any> LoadedContent(
    loader: Loader<T>,
    skeleton: @Composable () -> Unit,
    content: @Composable (T) -> Unit,
) {
    val value = loader.value
    val showSkeleton = rememberLoadingVisible(value == null && loader.error == null)
    ErrorNotice(loader.error, onRetry = loader::reload)
    if (value != null) content(value) else if (showSkeleton) skeleton()
}

// One user action at a time: ignores a second tap while busy and keeps
// its own error, which a background refresh never erases.
@Stable
class ActionRunner internal constructor(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    fun run(work: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = userErrorMessage(e)
            } finally {
                busy = false
            }
        }
    }
}

@Composable
fun rememberActionRunner(): ActionRunner {
    val scope = rememberCoroutineScope()
    return remember { ActionRunner(scope) }
}
