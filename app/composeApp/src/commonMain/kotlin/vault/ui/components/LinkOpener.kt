package vault.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler

// Opens an address in another app. `problem` is set when no app on this
// phone can show it, so the tap is never left without an answer.
@Stable
class LinkOpener internal constructor(private val handler: UriHandler, private val message: MutableState<String?>) {
    val problem: String? get() = message.value

    fun open(link: String, ifNoApp: String) {
        message.value = null
        try {
            handler.openUri(link)
        } catch (_: IllegalArgumentException) {
            message.value = ifNoApp
        }
    }
}

@Composable
fun rememberLinkOpener(): LinkOpener {
    val handler = LocalUriHandler.current
    val message = rememberSaveable { mutableStateOf<String?>(null) }
    return remember(handler) { LinkOpener(handler, message) }
}
