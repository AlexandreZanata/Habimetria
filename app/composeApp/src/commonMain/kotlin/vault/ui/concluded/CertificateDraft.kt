package vault.ui.concluded

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.CertificateIdentity
import vault.local.PersonalCertificateSigner
import vault.ui.files.LocalFilePicker
import vault.ui.files.PickedLocalFile
import vault.ui.verify.discardCopy

private const val MAX_CERTIFICATE_BYTES = 1_048_576L

// The certificate file and its password. Neither is ever saved: they live
// in memory, and the temporary copy is deleted with the form.
@Stable
internal class CertificateDraft(private val signer: PersonalCertificateSigner, private val files: LocalFilePicker) {
    var file by mutableStateOf<PickedLocalFile?>(null)
        private set
    var password by mutableStateOf("")
        private set

    // Set only after the password opened the file; signing needs it.
    var identity by mutableStateOf<CertificateIdentity?>(null)
        private set

    suspend fun choose() {
        // Many phones do not know the type of .p12 files.
        val picked = files.pick("*/*", MAX_CERTIFICATE_BYTES) ?: return
        clear()
        file = picked
    }

    fun type(value: String) {
        password = value
        identity = null
    }

    suspend fun check() {
        val path = file?.path ?: return
        val secret = password.toCharArray()
        identity = null
        identity = withContext(Dispatchers.Default) { signer.inspect(path, secret) }
    }

    fun clear() {
        file?.let { discardCopy(it.path) }
        file = null
        password = ""
        identity = null
    }
}

@Composable
internal fun rememberCertificateDraft(signer: PersonalCertificateSigner?, files: LocalFilePicker): CertificateDraft? {
    val draft = remember(signer) { signer?.let { CertificateDraft(it, files) } }
    DisposableEffect(draft) { onDispose { draft?.clear() } }
    return draft
}
