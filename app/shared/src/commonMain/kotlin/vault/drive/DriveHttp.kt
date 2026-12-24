package vault.drive

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.prepareRequest
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.readString

private const val CONNECT_MS = 15_000L
private const val SILENCE_MS = 60_000L
private const val ANSWER_MS = 60_000L
private const val MAX_ANSWER_BYTES = 256L * 1024

// The only way out to Google. The client is created on the first request.
internal class DriveHttp(private val open: () -> HttpClient) {
    private val client by lazy(open)

    // Every failure comes out as a DriveException, except a cancelled caller.
    suspend fun <T> send(
        extraMs: Long = 0,
        fill: HttpRequestBuilder.() -> Unit,
        answer: suspend (HttpResponse) -> T,
    ): T = try {
        client.prepareRequest {
            fill()
            timeout { requestTimeoutMillis = ANSWER_MS + extraMs }
        }.execute { response ->
            if (!response.status.isSuccess()) throw DriveException(driveFault(response.status.value, response.text()))
            answer(response)
        }
    } catch (e: CancellationException) {
        // The client also cancels a request that takes too long.
        currentCoroutineContext().ensureActive()
        throw DriveException(DriveFault.PASSING)
    } catch (e: DriveException) {
        throw e
    } catch (_: Exception) {
        throw DriveException(DriveFault.PASSING)
    }
}

// Cut at the limit: Google's answers here are far smaller.
internal suspend fun HttpResponse.text(): String = bodyAsChannel().readRemaining(MAX_ANSWER_BYTES).readString()

// A redirect could take the token or a photo to another host.
internal fun HttpClientConfig<*>.driveTransport() {
    followRedirects = false
    expectSuccess = false
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_MS
        socketTimeoutMillis = SILENCE_MS
    }
}
