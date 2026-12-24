package vault.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vault.ui.Strings
import vault.ui.brand.HabimetriaMark
import vault.ui.brand.brand
import vault.ui.components.BusyStatus
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading

private const val SLOW_START_MS = 700L

// Same picture as the system launch screen. Words appear only when the
// first checks take long enough to be noticed.
@Composable
internal fun StartingScreen() {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SLOW_START_MS)
        slow = true
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 280.dp).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            HabimetriaMark(size = 88.dp, tint = MaterialTheme.brand.title)
            if (slow) BusyStatus(OPENING)
        }
    }
}

@Composable
internal fun StartupFailedScreen(onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ScreenHeading(FAILED_TITLE, FAILED_BODY)
            PrimaryButton(Strings.tryAgain, onRetry)
        }
    }
}

private const val OPENING = "Abrindo suas vistorias…"
private const val FAILED_TITLE = "Não foi possível abrir suas vistorias"
private const val FAILED_BODY =
    "Suas fotos e relatórios continuam neste celular. Confira se há espaço livre e tente de novo. " +
        "Não desinstale o aplicativo: isso apaga os dados."
