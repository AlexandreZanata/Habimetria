package vault.ui.verify

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.TrustStore
import vault.local.db.TrustedIssuer
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger

// Everyone the user marked as known, with a way to undo it. Nothing is
// shown while the list is empty.
@Composable
internal fun KnownIssuers(trust: TrustStore, issuers: List<TrustedIssuer>, onChanged: () -> Unit) {
    if (issuers.isEmpty()) return
    var forgetting by rememberSaveable { mutableStateOf<String?>(null) }
    val offset = remember { deviceUtcOffsetMinutes() }
    SectionTitle(IssuerStrings.listTitle)
    SupportingText(IssuerStrings.listBody)
    RowsCard {
        issuers.forEachIndexed { index, issuer ->
            if (index > 0) RowDivider()
            ActionRow(
                title = issuer.label,
                onClick = null,
                supporting = formatDeviceDate(issuer.addedAtDevice, offset)?.let(IssuerStrings::since),
                trailing = {
                    IconButton({ forgetting = issuer.keyId }) {
                        Icon(Icons.Outlined.DeleteOutline, IssuerStrings.forget(issuer.label))
                    }
                },
            )
        }
    }
    issuers.firstOrNull { it.keyId == forgetting }?.let { issuer ->
        ForgetIssuerDialog(trust, issuer, onDismiss = { forgetting = null }, onForgotten = onChanged)
    }
}

@Composable
private fun ForgetIssuerDialog(trust: TrustStore, issuer: TrustedIssuer, onDismiss: () -> Unit, onForgotten: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = IssuerStrings.forgetTitle,
        confirmLabel = IssuerStrings.forgetAction,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                withContext(Dispatchers.Default) { trust.revoke(issuer.keyId) }
                onForgotten()
                onDismiss()
                messenger.show(IssuerStrings.forgotten)
            }
        },
    ) {
        BodyText(IssuerStrings.forgetBody(issuer.label))
        ErrorNotice(action.error)
    }
}
