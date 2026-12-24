package vault.ui.account

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import vault.local.newLocalId
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BusyStatus
import vault.ui.components.LoadingSkeleton
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.rememberLoadingVisible

// `Ajustes` > `Conta do Habimetria`. What runs and how it ended live in the
// process, so this screen only shows them.
@Composable
fun AccountScreen(container: AppContainer) {
    val account = container.account
    if (account == null) {
        // Such as a place saved by a version that had the account.
        ScrollScreen { Notice(AccountStrings.unavailable, NoticeKind.INFO) }
        return
    }
    val state = account.state
    val visit = rememberSaveable { newLocalId("account") }
    LaunchedEffect(state, visit) { state.open(visit) }
    val news = state.newsFor(visit)
    LaunchedEffect(state, news) { if (news != null) state.shown(news) }
    when (val phase = state.phase) {
        AccountPhase.Opening -> OpeningAccount(state, news)
        AccountPhase.Out -> EntryPage(account, news, ended = false, withDrive = container.drive != null)
        AccountPhase.Ended -> EntryPage(account, news, ended = true, withDrive = container.drive != null)
        is AccountPhase.In -> InsidePage(state, phase.profile, news)
        AccountPhase.DeletionUnknown -> DeletionUnknownPage(account, news)
        AccountPhase.Unreadable -> UnreadablePage(account, news)
    }
}

@Composable
private fun OpeningAccount(state: AccountState, news: AccountNews?) = ScrollScreen {
    ScreenHeading(AccountStrings.name)
    NewsNotice(news, state::reload)
    if (rememberLoadingVisible(state.work != null)) {
        LoadingSkeleton { repeat(2) { SkeletonCard { SkeletonLine(0.65f); SkeletonLine(0.4f) } } }
    }
}

// The buttons are at the end of the page and their answer comes at the top,
// so the page goes back there to show it.
@Composable
internal fun rememberNewsScroll(news: AccountNews?): ScrollState {
    val scroll = rememberScrollState()
    LaunchedEffect(news) { if (news != null) scroll.animateScrollTo(0) }
    return scroll
}

// How the last thing asked ended, at the top of every page of the account.
@Composable
internal fun NewsNotice(news: AccountNews?, onRetry: () -> Unit) {
    if (news == null) return
    Notice(news.text, news.kind, actionLabel = if (news.offersRetry) Strings.tryAgain else null, onAction = onRetry)
}

// Shown only when it takes long enough to notice.
@Composable
internal fun WorkStatus(work: AccountWork?) {
    if (rememberLoadingVisible(work != null) && work != null) BusyStatus(AccountStrings.working(work))
}
