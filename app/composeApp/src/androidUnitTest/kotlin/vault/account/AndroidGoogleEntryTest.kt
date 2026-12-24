package vault.account

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.ByteString.Companion.decodeBase64

@OptIn(ExperimentalCoroutinesApi::class)
class AndroidGoogleEntryTest {
    private val google = FakeCredentials()
    private val screen = GoogleSignInScreen().apply { attach(Activity()) }
    private fun entry(token: () -> String? = { "token" }) = AndroidGoogleEntry({ google }, screen, "1-web.apps.example") { token() }

    @BeforeTest fun mainThread() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun releaseMainThread() = Dispatchers.resetMain()

    // The server compares the digest Google signed with the bytes it gets.
    @Test fun googleGetsTheDigestAndTheServerTheBytes() = runTest {
        google.accept()
        val identity = assertIs<GoogleAnswer.Identity>(entry().ask())
        val option = assertIs<GetSignInWithGoogleOption>(google.requests.single().credentialOptions.single(), "alone in its request")
        assertEquals("token", identity.idToken)
        assertEquals("1-web.apps.example", option.serverClientId)
        assertEquals(GoogleNonce(identity.nonce.decodeBase64()!!.toByteArray()).digest, option.nonce)
        assertNotEquals(identity.nonce, option.nonce)
    }

    @Test fun everyEntryHasItsOwnBytes() = runTest {
        google.accept()
        val nonces = List(3) { assertIs<GoogleAnswer.Identity>(entry().ask()).nonce }
        assertEquals(3, nonces.toSet().size)
    }

    @Test fun whateverGoogleDoesThereIsAnAnswer() = runTest {
        google.answer = { it.onError(GetCredentialCancellationException()) }
        assertEquals(GoogleAnswer.Closed, entry().ask())
        google.answer = { throw SecurityException("old services") }
        assertEquals(GoogleAnswer.Unavailable, entry().ask())
        google.accept()
        assertEquals(GoogleAnswer.Unavailable, entry { null }.ask(), "another kind of credential")
        assertEquals(GoogleAnswer.Unavailable, entry { throw IllegalStateException("broken token") }.ask())
        google.answer = { }
        assertEquals(GoogleAnswer.Interrupted, entry().ask(), "no answer in time")
    }

    @Test fun withoutAnActivityGoogleIsNotAsked() = runTest {
        val closed = AndroidGoogleEntry({ google }, GoogleSignInScreen(), "1-web.apps.example") { "token" }
        assertEquals(GoogleAnswer.Interrupted, closed.ask())
        assertTrue(google.requests.isEmpty())
    }

    @Test fun aCallerThatGaveUpStaysCancelled() = runTest {
        val asking = async { entry().ask() }
        runCurrent()
        asking.cancel()
        asking.join()
        assertTrue(asking.isCancelled)
    }
}
