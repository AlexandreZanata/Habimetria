package vault.ui.account

import kotlinx.coroutines.CoroutineScope
import vault.account.AccountSessions
import vault.account.GoogleEntry

// The account this build offers: docs/02-product/optional_account.md. One per
// process, like everything it holds, so an entry, a sign-out or a deletion
// goes on when the screen that asked for it is recreated.
class OptionalAccount(
    val sessions: AccountSessions,
    google: GoogleEntry,
    origin: String,
    // Without them nobody can enter, but who is in can still leave.
    val hasGoogleServices: Boolean,
    scope: CoroutineScope,
) {
    val pages = AccountPages(origin)
    val state = AccountState(sessions, google, pages, scope)

    // Whether `Ajustes` shows the row.
    val isOffered: Boolean get() = hasGoogleServices || state.saved
}
