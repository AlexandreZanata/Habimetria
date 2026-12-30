package vault.google

import io.ktor.http.Parameters
import io.ktor.http.formUrlEncode
import io.ktor.http.parameters
import io.ktor.http.parseQueryString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import vault.account.GoogleNonce
import vault.drive.DRIVE_FILE_SCOPE

private const val AUTHORIZE = "https://accounts.google.com/o/oauth2/v2/auth"

// One system browser round trip. The two grants have different scopes,
// lifetimes and users. Neither request asks Google to combine prior grants.
internal class GoogleAuthorization(
    private val client: String,
    random: () -> ByteArray,
    private val server: String? = null,
) {
    private val state = random().toByteString().base64Url().trimEnd('=')
    private val verifier = random().toByteString().base64Url().trimEnd('=')
    val nonce = server?.let { GoogleNonce(random()) }
    val scheme = client.split('.').reversed().joinToString(".")
    private val redirect = "$scheme:/oauth2callback"

    val address: String = AUTHORIZE + "?" + parameters {
        append("client_id", client)
        append("redirect_uri", redirect)
        append("response_type", "code")
        append("state", state)
        append("code_challenge", verifier.encodeUtf8().sha256().base64Url().trimEnd('='))
        append("code_challenge_method", "S256")
        if (server == null) {
            append("scope", DRIVE_FILE_SCOPE)
            append("prompt", "select_account consent")
            append("access_type", "offline")
        } else {
            append("scope", "openid email profile")
            append("prompt", "select_account")
            append("access_type", "online")
            append("audience", server)
            append("nonce", requireNotNull(nonce).digest)
        }
    }.formUrlEncode()

    fun exchange(callback: String): Parameters {
        require(callback.length <= 8192 && '#' !in callback && callback.substringBefore('?') == redirect)
        val query = parseQueryString(callback.substringAfter('?'))
        require(query.getAll("state") == listOf(state))
        if (query["error"] == "access_denied") throw ConsentClosed()
        require("error" !in query)
        val code = requireNotNull(query.getAll("code")?.singleOrNull()?.takeIf { it.isNotBlank() })
        return parameters {
            append("client_id", client)
            append("grant_type", "authorization_code")
            append("code", code)
            append("redirect_uri", redirect)
            append("code_verifier", verifier)
            if (server != null) append("audience", server)
        }
    }
}

internal class ConsentClosed : Exception()
