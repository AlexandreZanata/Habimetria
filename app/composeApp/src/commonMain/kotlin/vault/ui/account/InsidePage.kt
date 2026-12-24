package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.account.AccountProfile
import vault.ui.components.BusyStatus
import vault.ui.components.ButtonPair
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.rememberLoadingVisible

// For who is in: who it is, the phones and the two ways out. Without the
// details, such as a first opening without network, leaving is still possible;
// deleting needs the server, so it waits for them.
@Composable
internal fun InsidePage(state: AccountState, profile: AccountProfile?, news: AccountNews?) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    val idle = state.work == null
    val signOut = @Composable { SecondaryButton(AccountStrings.signOut, state::signOut, enabled = idle) }
    val working = state.work?.takeIf { rememberLoadingVisible(true) }
    // Pinned: the list of phones may be longer than the screen, with its buttons at any height.
    ScrollScreen(
        scroll = rememberNewsScroll(news),
        footer = working?.let { work -> { BusyStatus(AccountStrings.working(work)) } },
    ) {
        ScreenHeading(profile?.name?.ifBlank { null } ?: AccountStrings.name, profile?.email)
        NewsNotice(news, state::reload)
        if (profile == null) {
            signOut()
        } else {
            AccountPhones(state)
            ButtonPair(
                secondary = signOut,
                primary = { SecondaryButton(DeletionStrings.delete, { deleting = true }, enabled = idle, destructive = true) },
            )
        }
    }
    if (deleting && profile != null) DeleteAccountDialog(onDismiss = { deleting = false }, onConfirm = state::delete)
}
