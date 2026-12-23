package vault.ui.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.runtime.Composable
import vault.ui.components.CheckRow
import vault.ui.components.SecondaryButton
import vault.ui.shell.LocalMessenger

// Shown only while it would fill something, and only blank fields change.
@Composable
internal fun FillFromProfile(form: ReportForm) {
    if (!form.draft.canFillFrom(form.profile)) return
    val messenger = LocalMessenger.current
    SecondaryButton(ReportDataStrings.fillFromProfile, icon = Icons.Outlined.Badge, onClick = {
        form.draft.fillFrom(form.profile)
        messenger.show(ReportDataStrings.filledFromProfile)
    })
}

// First use: starts `Meus dados` from what was typed in this report.
@Composable
internal fun KeepProfile(form: ReportForm) {
    if (!form.offersProfile) return
    CheckRow(
        ReportDataStrings.keepProfile, form.keepsProfile, form::keepProfile,
        supporting = if (form.draft.technical) ReportDataStrings.keepProfileTechnical else ReportDataStrings.keepProfileRental,
    )
}
