package vault.ui.account

import androidx.compose.runtime.Composable
import vault.ui.components.BodyText
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText

// For who is out, or whose access ended: what the account is and what it
// stores, read before the only button. Both read it, because entering again
// opens a new account when the former one was deleted.
@Composable
internal fun EntryPage(account: OptionalAccount, news: AccountNews?, ended: Boolean, withDrive: Boolean) {
    val state = account.state
    ScrollScreen(
        scroll = rememberNewsScroll(news),
        footer = if (!account.hasGoogleServices) null else {
            {
                WorkStatus(state.work)
                GoogleButton(EntryStrings.continueWithGoogle, state::enter, enabled = state.work == null)
            }
        },
    ) {
        ScreenHeading(if (ended) EntryStrings.endedTitle else AccountStrings.name)
        NewsNotice(news, state::reload)
        if (!account.hasGoogleServices) BodyText(EntryStrings.noGoogleServices)
        if (ended) BodyText(EntryStrings.endedBody)
        BodyText(EntryStrings.onlyIdentifies)
        BodyText(EntryStrings.whatFor)
        BodyText(EntryStrings.whatIsStored)
        BodyText(EntryStrings.googleLearns)
        BodyText(EntryStrings.optional)
        if (withDrive) SupportingText(EntryStrings.notDrive)
        AccountLinks(account.pages, beforeEntering = true)
    }
}
