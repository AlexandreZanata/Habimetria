package vault.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.account.accountOffered
import vault.ui.components.BodyText
import vault.ui.components.PanelCard
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// Version, and what the app does and does not do.
@Composable
fun AboutScreen(container: AppContainer) = ScrollScreen {
    val withDrive = container.drive != null
    val withAccount = accountOffered(container.account)
    ScreenHeading(Strings.appName, AboutStrings.version(container.versionName))
    BodyText(AboutStrings.summary)
    SectionTitle(AboutStrings.doesTitle)
    Statements(AboutStrings.does(withDrive, withAccount), Icons.Filled.Check)
    SectionTitle(AboutStrings.doesNotTitle)
    Statements(AboutStrings.doesNot, Icons.Outlined.Block)
    AboutStrings.trademark(withDrive, withAccount)?.let { SupportingText(it) }
}

@Composable
private fun Statements(texts: List<String>, icon: ImageVector) = PanelCard {
    texts.forEach { text ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp).size(20.dp),
            )
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
