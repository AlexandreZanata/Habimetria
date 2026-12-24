package vault.ui.start

import androidx.compose.runtime.Composable
import vault.local.db.LocalProperty
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// The typed address is already registered. Only the user knows whether it
// is the same place, so all three ways out are offered.
@Composable
internal fun KnownAddressDialog(
    property: LocalProperty,
    onUse: () -> Unit,
    onRegisterAnyway: () -> Unit,
    onDismiss: () -> Unit,
) = ConfirmDialog(
    title = AddressStrings.knownTitle,
    confirmLabel = AddressStrings.useKnown,
    dismissLabel = AddressStrings.fixAddress,
    onConfirm = onUse,
    onDismiss = onDismiss,
) {
    BodyText(property.displayName)
    property.addressBelowName?.let { SupportingText(it) }
    SupportingText(AddressStrings.knownBody)
    SecondaryButton(AddressStrings.registerAnyway, onRegisterAnyway)
}
