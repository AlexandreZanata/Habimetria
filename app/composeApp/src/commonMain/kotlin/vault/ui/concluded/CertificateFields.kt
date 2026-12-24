package vault.ui.concluded

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import vault.local.CertificateIdentity
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.components.BusyStatus
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.VaultTextField
import vault.ui.verify.certificateHolder

// Three steps in order: the file, its password, and whose it is. Signing
// stays closed until the holder is on screen.
@Composable
internal fun CertificateFields(draft: CertificateDraft, busy: Boolean, checking: Boolean, onChoose: () -> Unit, onCheck: () -> Unit) {
    val file = draft.file
    SupportingText(DeclarationStrings.certificateAbout)
    if (file != null) SupportingText(DeclarationStrings.chosen(file.name))
    SecondaryButton(
        if (file == null) DeclarationStrings.chooseCertificate else DeclarationStrings.changeCertificate,
        onChoose, icon = Icons.Outlined.Badge, enabled = !busy,
    )
    if (file == null) return
    PasswordField(draft.password, draft::type, enabled = !busy)
    val identity = draft.identity
    when {
        checking -> BusyStatus(DeclarationStrings.checkingCertificate)
        identity == null -> SecondaryButton(
            DeclarationStrings.checkCertificate, onCheck, enabled = !busy && draft.password.isNotEmpty(),
        )
        else -> HolderNotice(identity)
    }
}

@Composable
private fun HolderNotice(identity: CertificateIdentity) {
    val offset = remember { deviceUtcOffsetMinutes() }
    Notice(
        DeclarationStrings.validity(
            formatDeviceDate(identity.validFrom, offset) ?: identity.validFrom,
            formatDeviceDate(identity.validUntil, offset) ?: identity.validUntil,
        ),
        NoticeKind.INFO,
        title = DeclarationStrings.holder(certificateHolder(identity.subject)),
    )
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, enabled: Boolean) {
    var visible by remember { mutableStateOf(false) }
    VaultTextField(
        value, onChange, DeclarationStrings.password,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton({ visible = !visible }) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (visible) DeclarationStrings.hidePassword else DeclarationStrings.showPassword,
                )
            }
        },
    )
}
