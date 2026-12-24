package vault.ui.start

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.runtime.Composable
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.db.LocalProperty
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen

// First question. No answer is suggested: each one says what it leads to.
@Composable
internal fun KindQuestion(known: LocalProperty?, chosen: String?, onChoose: (String) -> Unit) = ScrollScreen {
    ScreenHeading(StartStrings.kindTitle)
    if (known != null) PropertyInQuestion(known.displayName, known.addressBelowName)
    startKinds.forEach { kind ->
        ChoiceCard(
            title = StartStrings.kindName(kind),
            icon = when (kind) {
                KIND_ENTRY -> Icons.AutoMirrored.Outlined.Login
                KIND_EXIT -> Icons.AutoMirrored.Outlined.Logout
                else -> Icons.Outlined.Architecture
            },
            onClick = { onChoose(kind) },
            supporting = StartStrings.kindConsequence(kind),
            chosen = kind == chosen,
        )
    }
}
