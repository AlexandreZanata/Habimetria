package vault.ui.account

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import vault.ui.components.ButtonPair
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.SecondaryButton
import vault.ui.components.VaultTextField

private val asksEmail = setOf(AccountMode.LOGIN, AccountMode.REGISTER, AccountMode.RECOVERY)
private val asksProof = setOf(AccountMode.VERIFY, AccountMode.RESET)
private val asksPassword = setOf(AccountMode.LOGIN, AccountMode.VERIFY, AccountMode.RESET)

// Sign in, sign up and recovery, one question at a time. The e-mail is
// kept across screens; secrets are not saved anywhere.
@Composable
internal fun AccountForms(state: AccountState) {
    var mode by rememberSaveable { mutableStateOf(AccountMode.LOGIN) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var proof by remember { mutableStateOf("") }
    val forgetSecrets = {
        password = ""
        confirmation = ""
        proof = ""
    }
    fun show(next: AccountMode) {
        mode = next
        forgetSecrets()
        state.clearFeedback()
    }
    // Keeps the confirmation message of the step that just ended.
    val signInNext = {
        forgetSecrets()
        mode = AccountMode.LOGIN
    }

    ScreenHeading(AccountStrings.title(mode), AccountStrings.body)
    if (mode in asksEmail) {
        VaultTextField(email, { email = it }, AccountStrings.email, enabled = !state.busy, keyboardOptions = options(KeyboardType.Email))
    }
    if (mode in asksProof) VaultTextField(proof, { proof = it }, AccountStrings.proof, enabled = !state.busy)
    if (mode in asksPassword) {
        SecretField(password, { password = it }, AccountStrings.password, !state.busy, AccountStrings.passwordRule.takeIf { mode in asksProof })
    }
    if (mode == AccountMode.RESET) SecretField(confirmation, { confirmation = it }, AccountStrings.repeatPassword, !state.busy)

    PrimaryButton(
        AccountStrings.submit(mode),
        {
            when (mode) {
                AccountMode.LOGIN -> state.login(email, password, forgetSecrets)
                AccountMode.REGISTER -> state.requestVerification(email)
                AccountMode.VERIFY -> state.verify(proof, password, signInNext)
                AccountMode.RECOVERY -> state.requestRecovery(email)
                AccountMode.RESET -> state.reset(proof, password, confirmation, signInNext)
            }
        },
        enabled = !state.busy,
    )
    if (mode == AccountMode.LOGIN && state.hasSaved) {
        ButtonPair(
            secondary = { SecondaryButton(AccountStrings.signOutHere, state::signOut, enabled = !state.busy) },
            primary = { SecondaryButton(AccountStrings.resume, state::resume, enabled = !state.busy) },
        )
    }
    val links = mode.others().map { (next, label) ->
        @Composable { SecondaryButton(label, { show(next) }, enabled = !state.busy) }
    }
    if (links.size == 2) ButtonPair(links[1], links[0]) else links.forEach { it() }
}

private fun AccountMode.others(): List<Pair<AccountMode, String>> = when (this) {
    AccountMode.LOGIN -> listOf(
        AccountMode.REGISTER to AccountStrings.title(AccountMode.REGISTER),
        AccountMode.RECOVERY to AccountStrings.forgotten,
    )
    AccountMode.REGISTER -> listOf(AccountMode.VERIFY to AccountStrings.haveVerification, backToLogin)
    AccountMode.RECOVERY -> listOf(AccountMode.RESET to AccountStrings.haveRecovery, backToLogin)
    AccountMode.VERIFY, AccountMode.RESET -> listOf(backToLogin)
}

private val backToLogin = AccountMode.LOGIN to AccountStrings.backToLogin

@Composable
private fun SecretField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean, helper: String? = null) =
    VaultTextField(
        value, onChange, label,
        helper = helper, enabled = enabled,
        keyboardOptions = options(KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
    )

private fun options(type: KeyboardType) = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next)
