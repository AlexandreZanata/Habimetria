package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.account.AccountProfile
import vault.ui.components.ButtonPair
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton

// For who is in: who it is, the phones and the two ways out. Without the
// details, such as a first opening without network, leaving is still possible;
// deleting needs the server, so it waits for them.
@Composable
internal fun InsidePage(state: AccountState, profile: AccountProfile?, news: AccountNews?) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    val idle = state.work == null
    val signOut = @Composable { SecondaryButton(AccountStrings.signOut, state::signOut, enabled = idle) }
    ScrollScreen(scroll = rememberNewsScroll(news)) {
        ScreenHeading(profile?.name?.ifBlank { null } ?: AccountStrings.name, profile?.email)
        NewsNotice(news, state::reload)
        WorkStatus(state.work)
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
