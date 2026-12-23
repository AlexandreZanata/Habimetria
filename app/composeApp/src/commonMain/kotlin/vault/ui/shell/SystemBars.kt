package vault.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf

// Icon color of the system bars, decided by what is drawn behind them:
// the pine header keeps light icons in both appearances.
data class SystemBars(val lightStatusIcons: Boolean, val lightNavigationIcons: Boolean)

val LocalSystemBars = staticCompositionLocalOf<(SystemBars) -> Unit> { {} }

@Composable
internal fun SystemBarsEffect(lightStatusIcons: Boolean, lightNavigationIcons: Boolean) {
    val apply = LocalSystemBars.current
    LaunchedEffect(lightStatusIcons, lightNavigationIcons, apply) {
        apply(SystemBars(lightStatusIcons, lightNavigationIcons))
    }
}
