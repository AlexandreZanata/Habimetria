package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.account.DeviceSession
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.components.Badge
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

// The phones where the person entered. The one in the hand comes first and has
// no button here: `Sair da conta` is what ends it.
@Composable
internal fun AccountPhones(state: AccountState) {
    val current by state.thisPhone.collectAsState()
    var ending by rememberSaveable { mutableStateOf<String?>(null) }
    val phones = state.phones
    SectionTitle(AccountStrings.phones)
    if (phones == null && state.work == null) SupportingText(AccountStrings.phonesNotLoaded)
    phones.orEmpty().sortedByDescending { it.id == current }.forEach { phone ->
        PhoneCard(phone, isThis = phone.id == current, enabled = state.work == null) { ending = phone.id }
    }
    phones?.firstOrNull { it.id == ending }?.let { phone ->
        ConfirmDialog(
            title = AccountStrings.endAccessTitle,
            confirmLabel = AccountStrings.endAccess,
            destructive = true,
            onDismiss = { ending = null },
            onConfirm = {
                ending = null
                state.endAccess(phone)
            },
        ) { BodyText(AccountStrings.endAccessBody(phone.label)) }
    }
}

@Composable
private fun PhoneCard(phone: DeviceSession, isThis: Boolean, enabled: Boolean, onEnd: () -> Unit) = PanelCard {
    if (isThis) Badge(AccountStrings.thisPhone)
    BodyText(phone.label)
    SupportingText(
        AccountStrings.lastUse(AccountStrings.platform(phone.platform), formatDeviceDate(phone.lastUsedAt, deviceUtcOffsetMinutes())),
    )
    if (!isThis) SecondaryButton(AccountStrings.endAccess, onEnd, enabled = enabled, destructive = true)
}
