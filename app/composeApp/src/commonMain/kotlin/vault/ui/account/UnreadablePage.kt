package vault.ui.account

import androidx.compose.runtime.Composable
import vault.ui.components.NoticeKind
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen

// The access saved on the phone does not open. Erasing it is the way out, and
// the account can still be deleted on the public page.
@Composable
internal fun UnreadablePage(account: OptionalAccount, news: AccountNews?) = ScrollScreen(scroll = rememberNewsScroll(news)) {
    ScreenHeading(AccountStrings.name)
    NewsNotice(news ?: AccountNews(AccountStrings.unreadable, NoticeKind.WARNING), account.state::reload)
    WorkStatus(account.state.work)
    ForgetAccess(account.state)
    AccountLinks(account.pages)
}
