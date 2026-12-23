package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.account.AccountSessions
import vault.ui.HostedService
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.BusyStatus
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton

// The optional hosted account. The address of the service belongs to the
// build; the user is never asked for one.
@Composable
fun AccountScreen(factory: ((String) -> AccountSessions)?) {
    val origin = HostedService.ORIGIN
    if (origin == null || factory == null) {
        ScrollScreen { Notice(AccountStrings.unavailable, NoticeKind.INFO) }
        return
    }
    val scope = rememberCoroutineScope()
    val sessions = remember(origin) { factory(origin) }
    val state = remember(sessions) { AccountState(sessions, scope) }
    DisposableEffect(sessions) { onDispose { sessions.close() } }
    LaunchedEffect(state) { state.open() }
    var forgetting by rememberSaveable { mutableStateOf(false) }

    ScrollScreen {
        state.message?.let { Notice(it, NoticeKind.SUCCESS) }
        // Before the service is open there is nothing else to try again.
        ErrorNotice(state.error, onRetry = if (state.opened) null else state::open)
        val profile = state.profile
        when {
            !state.opened -> if (state.busy) BusyStatus(AccountStrings.connecting)
            profile == null -> AccountForms(state)
            else -> AccountDevices(state, profile)
        }
        if (state.opened && state.busy) BusyStatus(AccountStrings.working)
        if (state.canForget) SecondaryButton(AccountStrings.forgetCredentials, { forgetting = true }, enabled = !state.busy, destructive = true)
    }
    if (forgetting) {
        ConfirmDialog(
            title = AccountStrings.forgetTitle,
            confirmLabel = Strings.delete,
            destructive = true,
            onDismiss = { forgetting = false },
            onConfirm = {
                forgetting = false
                state.forgetCredentials()
            },
        ) { BodyText(AccountStrings.forgetBody) }
    }
}
