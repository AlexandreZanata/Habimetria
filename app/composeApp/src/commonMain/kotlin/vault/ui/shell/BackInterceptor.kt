package vault.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import vault.nav.VaultNavigator

// Lets a screen with inner steps answer Back first, for the arrow and the
// system gesture alike. Return false to let the navigator go up.
@Composable
fun BackInterceptor(navigator: VaultNavigator, enabled: Boolean = true, onBack: () -> Boolean) {
    val current by rememberUpdatedState(onBack)
    DisposableEffect(navigator, enabled) {
        val handler = if (enabled) navigator.handleBack { current() } else null
        onDispose { handler?.remove() }
    }
}
