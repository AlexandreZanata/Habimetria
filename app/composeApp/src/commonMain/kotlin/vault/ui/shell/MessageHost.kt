package vault.ui.shell

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import vault.ui.components.FooterSpace

// Short messages, above the keyboard and above the pinned button.
@Composable
internal fun MessageHost(messages: SnackbarHostState, footer: FooterSpace) {
    val space = with(LocalDensity.current) { footer.height.toDp() }
    SnackbarHost(
        messages,
        Modifier.windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)).padding(bottom = space),
    )
}
