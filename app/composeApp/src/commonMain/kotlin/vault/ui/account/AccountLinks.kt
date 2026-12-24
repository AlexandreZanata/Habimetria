package vault.ui.account

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.runtime.Composable
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.rememberLinkOpener
import vault.ui.settings.PrivacyStrings

// The public pages, opened in the browser. Deleting is always one of them: it
// is the way for who has no session. The other two are read before entering.
@Composable
internal fun AccountLinks(pages: AccountPages, beforeEntering: Boolean = false) {
    val links = rememberLinkOpener()
    fun open(url: String) = links.open(url, PrivacyStrings.noBrowser(url))
    RowsCard {
        if (beforeEntering) {
            ActionRow(EntryStrings.terms, { open(pages.terms) }, icon = Icons.Outlined.Description)
            RowDivider()
            ActionRow(EntryStrings.policy, { open(pages.policy) }, icon = Icons.Outlined.Policy)
            RowDivider()
        }
        ActionRow(
            EntryStrings.deletionPage, { open(pages.deletion) },
            icon = Icons.Outlined.PersonRemove, supporting = EntryStrings.deletionPageBody,
        )
    }
    ErrorNotice(links.problem)
}
