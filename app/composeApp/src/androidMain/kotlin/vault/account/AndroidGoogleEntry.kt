package vault.account

import android.content.Context
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

// The person may add an account or type a password over there. An answer that
// never comes must not hold the screen forever either.
private const val ANSWER_TIMEOUT_MS = 600_000L

private val GOOGLE_TOKENS = setOf(
    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL,
)

// Google's own screen through Credential Manager. It asks for the basic
// identity only: no Drive scope and no access token. The token exists in
// memory until it is sent once: docs/03-architecture/google_sign_in.md.
class AndroidGoogleEntry internal constructor(
    credentials: () -> CredentialManager,
    private val screen: GoogleSignInScreen,
    private val serverClientId: String,
    private val tokenIn: (Credential) -> String?,
) : GoogleEntry {
    constructor(context: Context, screen: GoogleSignInScreen, serverClientId: String) :
        this({ CredentialManager.create(context) }, screen, serverClientId, ::googleToken)

    private val manager by lazy(credentials)
    private val choice = GoogleChoice(credentials)

    override suspend fun ask(): GoogleAnswer = try {
        val nonce = GoogleNonce(ByteArray(32).also(SecureRandom()::nextBytes))
        // Google accepts this option only when it is alone in the request.
        val google = GetSignInWithGoogleOption.Builder(serverClientId).setNonce(nonce.digest).build()
        val credential = withTimeoutOrNull(ANSWER_TIMEOUT_MS) {
            screen.over { manager.getCredential(it, GetCredentialRequest(listOf(google))).credential }
        }
        val token = credential?.let(tokenIn)
        when {
            credential == null -> GoogleAnswer.Interrupted
            token == null -> GoogleAnswer.Unavailable.also { logAccountProblem("not a Google identity") }
            else -> GoogleAnswer.Identity(token, nonce.value)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        e.toAnswer().also { logAccountProblem("sign-in $it, ${e.javaClass.simpleName}") }
    } catch (e: Exception) {
        // Such as Google services too old for this call.
        GoogleAnswer.Unavailable.also { logAccountProblem("sign-in $it, ${e.javaClass.simpleName}") }
    }

    override suspend fun forget() = choice.forget()
}

// Null for another kind of credential, which was never asked for.
private fun googleToken(credential: Credential): String? =
    if (credential.type in GOOGLE_TOKENS) GoogleIdTokenCredential.createFrom(credential.data).idToken else null
