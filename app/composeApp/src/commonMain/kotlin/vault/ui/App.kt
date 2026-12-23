package vault.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import vault.local.ThemeMode
import vault.ui.shell.LocalMessenger
import vault.ui.shell.LocalSystemBars
import vault.ui.shell.Messenger
import vault.ui.shell.StartingScreen
import vault.ui.shell.StartupFailedScreen
import vault.ui.shell.SystemBars
import vault.ui.shell.SystemBarsEffect

// Root of the interface. onSystemBars tells the platform which icon color
// is readable, since the appearance may differ from the system setting.
@Composable
fun App(container: AppContainer, onSystemBars: (SystemBars) -> Unit = {}) {
    val mode by container.theme.mode.collectAsState()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalSystemBars provides onSystemBars) {
        HabimetriaTheme(dark) { AppContent(container, dark) }
    }
}

@Composable
private fun AppContent(container: AppContainer, dark: Boolean) {
    val startup by container.startup.state.collectAsState()
    if (startup != StartupState.Ready) SystemBarsEffect(lightStatusIcons = dark, lightNavigationIcons = dark)
    when (startup) {
        StartupState.Starting -> StartingScreen()
        StartupState.Failed -> StartupFailedScreen(container.startup::retry)
        StartupState.Ready -> {
            val scope = rememberCoroutineScope()
            val messenger = remember { Messenger(SnackbarHostState(), scope) }
            CompositionLocalProvider(LocalMessenger provides messenger) { AppNavigation(container, dark) }
        }
    }
}
