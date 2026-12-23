package vault.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.account.AccountProfile
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.components.ButtonPair
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.LoadingSkeleton
import vault.ui.components.PanelCard
import vault.ui.components.ScreenHeading
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.rememberLoadingVisible

// Who is signed in and which devices can use the account.
@Composable
internal fun AccountDevices(state: AccountState, profile: AccountProfile) {
    var ending by rememberSaveable { mutableStateOf<String?>(null) }
    val devices = state.devices
    ScreenHeading(profile.name.ifBlank { AccountStrings.myAccount }, profile.email)
    SectionTitle(AccountStrings.devices)
    if (rememberLoadingVisible(state.busy && devices == null)) {
        LoadingSkeleton { repeat(2) { SkeletonCard { SkeletonLine(0.65f); SkeletonLine(0.4f) } } }
    }
    if (devices == null && !state.busy) SupportingText(AccountStrings.devicesNotLoaded)
    if (devices != null && devices.isEmpty()) SupportingText(AccountStrings.noDevices)
    devices.orEmpty().forEach { device ->
        PanelCard {
            BodyText(device.label)
            SupportingText(
                AccountStrings.lastUse(
                    AccountStrings.platform(device.platform), formatDeviceDate(device.lastUsedAt, deviceUtcOffsetMinutes()),
                ),
            )
            SecondaryButton(AccountStrings.endSession, { ending = device.id }, enabled = !state.busy, destructive = true)
        }
    }
    ButtonPair(
        secondary = { SecondaryButton(AccountStrings.signOut, state::signOut, enabled = !state.busy) },
        primary = { SecondaryButton(AccountStrings.refreshDevices, state::refresh, enabled = !state.busy) },
    )

    devices?.firstOrNull { it.id == ending }?.let { device ->
        ConfirmDialog(
            title = AccountStrings.endSessionTitle,
            confirmLabel = AccountStrings.endSession,
            destructive = true,
            onDismiss = { ending = null },
            onConfirm = {
                ending = null
                state.revoke(device.id)
            },
        ) { BodyText(AccountStrings.endSessionBody(device.label)) }
    }
}
