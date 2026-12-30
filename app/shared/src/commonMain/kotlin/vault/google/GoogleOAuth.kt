package vault.google

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString.Companion.decodeBase64
import vault.account.GoogleAnswer
import vault.account.GoogleEntry
import vault.drive.DriveGrant

private const val GOOGLE = "https://oauth2.googleapis.com"
private const val LIMIT = 16_384L

internal fun HttpClientConfig<*>.googleTransport() {
    followRedirects = false
    expectSuccess = false
    install(HttpTimeout) { requestTimeoutMillis = 12_000; connectTimeoutMillis = 5_000; socketTimeoutMillis = 12_000 }
}

internal class GoogleOAuth(
    private val client: String,
    private val random: () -> ByteArray,
    private val open: suspend (address: String, scheme: String) -> String?,
    createClient: () -> HttpClient,
) {
    private val http by lazy(createClient)

    fun entry(server: String): GoogleEntry = object : GoogleEntry {
        override suspend fun ask(): GoogleAnswer = try {
            val proof = GoogleAuthorization(client, random, server)
            val nonce = requireNotNull(proof.nonce)
            val id = requireNotNull(authorize(proof).field("id_token"))
            // Early rejection only. The server verifies the signature, issuer,
            // audience, nonce, expiration, replay and verified e-mail.
            val payload = id.split('.').also { require(it.size == 3) }[1]
            val claims = Json.parseToJsonElement(requireNotNull(payload.decodeBase64()).utf8()).jsonObject
            require(claims.field("aud") == server && claims.field("nonce") == nonce.digest)
            GoogleAnswer.Identity(id, nonce.value)
        } catch (_: ConsentClosed) {
            GoogleAnswer.Closed
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            GoogleAnswer.Interrupted
        }

        // An ephemeral browser keeps no choice. Never revoke Drive here.
        override suspend fun forget() = Unit
    }

    suspend fun connect() = authorize(GoogleAuthorization(client, random))

    private suspend fun authorize(proof: GoogleAuthorization): JsonObject {
        val callback = withTimeoutOrNull(600_000L) {
            open(proof.address, proof.scheme) ?: throw ConsentClosed()
        } ?: throw GrantFailure(DriveGrant.Unreachable)
        return exchange(proof.exchange(callback))
    }

    suspend fun refresh(secret: String) = exchange(parameters {
        append("grant_type", "refresh_token")
        append("refresh_token", secret)
        append("client_id", client)
    })

    suspend fun revoke(secret: String) = http.preparePost("$GOOGLE/revoke") {
        setBody(FormDataContent(parameters { append("token", secret) }))
    }.execute { it.status.isSuccess() }

    private suspend fun exchange(form: Parameters) = http.preparePost("$GOOGLE/token") {
        setBody(FormDataContent(form))
    }.execute {
        val bytes = it.bodyAsChannel().readRemaining(LIMIT + 1).readByteArray()
        require(bytes.size <= LIMIT)
        val body = Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
        if (!it.status.isSuccess()) throw GrantFailure(when (body.field("error")) {
            "invalid_grant", "invalid_scope" -> DriveGrant.NeedsUser
            "invalid_client", "unauthorized_client" -> DriveGrant.NotEnabled
            else -> DriveGrant.Unreachable
        })
        body
    }
}

internal fun JsonObject.field(name: String): String? =
    get(name)?.jsonPrimitive?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

internal class GrantFailure(val reason: DriveGrant) : Exception()
