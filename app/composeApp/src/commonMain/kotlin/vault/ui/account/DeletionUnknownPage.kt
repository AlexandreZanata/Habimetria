package vault.ui.account

import androidx.compose.runtime.Composable
import vault.ui.components.BodyText
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText

// A deletion whose answer was lost. It never offers to enter again: that would
// create the account anew. When the session was lost too, no check can prove
// anything any more, so the two other ways out are here.
@Composable
internal fun DeletionUnknownPage(account: OptionalAccount, news: AccountNews?) {
    val state = account.state
    ScrollScreen(scroll = rememberNewsScroll(news), footer = {
        WorkStatus(state.work)
        PrimaryButton(DeletionStrings.check, state::check, enabled = state.work == null)
    }) {
        ScreenHeading(AccountStrings.name)
        Notice(DeletionStrings.unknown, NoticeKind.WARNING)
        BodyText(DeletionStrings.unknownBody)
        NewsNotice(news, state::reload)
        SupportingText(DeletionStrings.ifCheckFails)
        AccountLinks(account.pages)
        ForgetAccess(state)
    }
}
