package vault.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.ui.brand.brand

val ScreenPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
val ScreenSpacing = Arrangement.spacedBy(12.dp)

// Every screen is scrolling content plus an optional pinned footer. The
// keyboard is applied once, here, so the footer rides above it and no
// focused field hides behind it.
@Composable
fun ScrollScreen(
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(ScreenPadding),
            verticalArrangement = ScreenSpacing,
            content = content,
        )
        if (footer != null) PinnedFooter(footer)
    }
}

@Composable
fun ListScreen(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = state,
            contentPadding = ScreenPadding,
            verticalArrangement = ScreenSpacing,
            content = content,
        )
        if (footer != null) PinnedFooter(footer)
    }
}

@Composable
private fun PinnedFooter(content: @Composable ColumnScope.() -> Unit) {
    val space = LocalFooterSpace.current
    val me = remember { Any() }
    DisposableEffect(space) { onDispose { space.release(me) } }
    Surface(Modifier.onSizeChanged { space.take(me, it.height) }, color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

// The question or statement that explains the screen.
@Composable
fun ScreenHeading(title: String, body: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            color = MaterialTheme.brand.title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (body != null) SupportingText(body)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = MaterialTheme.brand.title,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(top = 8.dp).semantics { heading() },
    )
}

@Composable
fun BodyText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun SupportingText(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}
