package vault.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vault.local.JourneyStep
import vault.nav.Route
import vault.nav.WindowClass
import vault.nav.maxContentWidthDp
import vault.nav.windowClassFor
import vault.ui.Strings
import vault.ui.brand.HabimetriaMark
import vault.ui.brand.brand
import vault.ui.components.FooterSpace
import vault.ui.components.LocalFooterSpace

// What surrounds a screen. `step` turns the journey chrome on: no
// destinations, the step header and an explicit way out.
class ShellChrome(
    val title: String,
    val destination: Route,
    val canGoBack: Boolean,
    val step: JourneyStep? = null,
    val showLeave: Boolean = false,
    val showDestinations: Boolean = step == null,
)

class ShellActions(
    val onBack: () -> Unit,
    val onSelect: (Route) -> Unit,
    val onStep: (JourneyStep) -> Unit,
    val onLeave: () -> Unit,
)

// Single inset boundary: the Scaffold consumes system bars once and the
// screen components apply the keyboard once. Content keeps a readable
// width on tablets and foldables.
@Composable
fun VaultShell(
    chrome: ShellChrome,
    actions: ShellActions,
    messages: SnackbarHostState,
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val footer = remember { FooterSpace() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = windowClassFor(maxWidth.value.toInt()) == WindowClass.COMPACT
        SystemBarsEffect(lightStatusIcons = true, lightNavigationIcons = dark || (compact && chrome.showDestinations))
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    Masthead(chrome, actions)
                    if (chrome.step != null) JourneyHeader(chrome.step, actions.onStep)
                }
            },
            bottomBar = {
                if (compact && chrome.showDestinations) DestinationsBar(chrome.destination, actions.onSelect)
            },
            snackbarHost = { MessageHost(messages, footer) },
        ) { inner ->
            val rail = !compact && chrome.showDestinations
            val area = contentArea(inner, rail)
            Row(Modifier.padding(area).consumeWindowInsets(area).fillMaxSize()) {
                if (rail) DestinationsRail(chrome.destination, actions.onSelect)
                val below = PaddingValues(bottom = if (rail) inner.calculateBottomPadding() else 0.dp)
                BoxWithConstraints(Modifier.weight(1f).padding(below).consumeWindowInsets(below).fillMaxSize()) {
                    val cap = maxContentWidthDp(windowClassFor(maxWidth.value.toInt()))
                    val width = if (cap > 0) Modifier.widthIn(max = cap.dp) else Modifier
                    Box(width.align(Alignment.TopCenter).fillMaxWidth()) {
                        CompositionLocalProvider(LocalFooterSpace provides footer, content = content)
                    }
                }
            }
        }
    }
}

// The rail colors the strip beside a camera cutout and the one under the
// navigation bar, so it takes the start and bottom insets itself.
@Composable
private fun contentArea(inner: PaddingValues, rail: Boolean): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = if (rail) 0.dp else inner.calculateStartPadding(direction),
        top = inner.calculateTopPadding(),
        end = inner.calculateEndPadding(direction),
        bottom = if (rail) 0.dp else inner.calculateBottomPadding(),
    )
}

@Composable
private fun Masthead(chrome: ShellChrome, actions: ShellActions) {
    val brand = MaterialTheme.brand
    Row(
        Modifier.fillMaxWidth().background(brand.chrome)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = 64.dp).padding(start = if (chrome.canGoBack) 4.dp else 20.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (chrome.canGoBack) 4.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chrome.canGoBack) {
            IconButton(actions.onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, Strings.back, tint = brand.onChrome)
            }
        } else {
            HabimetriaMark(size = 36.dp, tint = brand.onChrome)
        }
        Text(
            chrome.title,
            color = brand.onChrome,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (chrome.showLeave) {
            TextButton(
                actions.onLeave,
                colors = ButtonDefaults.textButtonColors(contentColor = brand.onChrome),
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = Strings.leaveDescription },
            ) { Text(Strings.leave) }
        }
    }
}
