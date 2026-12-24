package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

// Whether the screens of the app mention the account. A saved session keeps
// it on a phone without Google services, so the phone is read again whenever
// one of them opens.
@Composable
fun accountOffered(account: OptionalAccount?): Boolean {
    if (account == null) return false
    LaunchedEffect(account) { account.state.look() }
    return account.isOffered
}
