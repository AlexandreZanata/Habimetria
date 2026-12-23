package vault.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.request.forms.submitForm
import io.ktor.http.isSuccess
import io.ktor.http.parameters

private const val REVOKE_URL = "https://oauth2.googleapis.com/revoke"

// Gives the permission back when the account e-mail is unknown: the token
// itself says whose permission it is. It goes in the body, never in the
// address. https://developers.google.com/identity/protocols/oauth2/native-app
internal class TokenRevocation(private val engine: HttpClientEngineFactory<*>) {
    suspend fun revoke(token: String): Boolean = HttpClient(engine).use { client ->
        client.submitForm(REVOKE_URL, parameters { append("token", token) }).status.isSuccess()
    }
}
