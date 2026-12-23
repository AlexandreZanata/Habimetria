package vault.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.runtime.Composable
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.RowsCard
import vault.ui.components.rememberLinkOpener

// The page opens in the browser, never inside the app.
@Composable
internal fun PolicyLink(url: String) {
    val links = rememberLinkOpener()
    RowsCard {
        ActionRow(
            PrivacyStrings.policy, { links.open(url, PrivacyStrings.noBrowser(url)) },
            icon = Icons.Outlined.Policy, supporting = PrivacyStrings.policyBody,
        )
    }
    ErrorNotice(links.problem)
}
