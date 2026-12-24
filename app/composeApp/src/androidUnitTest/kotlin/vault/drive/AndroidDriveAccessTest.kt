package vault.drive

import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class AndroidDriveAccessTest {
    private val google = FakeAuthorization()

    private fun access(revocation: MockRequestHandler = { error("no request expected") }) =
        AndroidDriveAccess({ google.client }, DriveConsentScreen(), engineOf(revocation))

    @Test fun aTokenComesOnlyWithTheScope() = runTest {
        assertEquals("token", assertIs<DriveGrant.Granted>(access().token(null)).token)
        google.authorized = { Tasks.forResult(allowed("token", scopes = listOf("openid"))) }
        assertEquals(DriveGrant.NeedsUser, access().token(null))
        assertEquals(DriveGrant.Refused, access().connect())
        google.authorized = { Tasks.forResult(allowed(token = null)) }
        assertEquals(DriveGrant.NeedsUser, access().token(null))
    }

    @Test fun theSilentTokenNeverOpensAScreen() = runTest {
        google.authorized = { Tasks.forResult(needsScreen()) }
        assertEquals(DriveGrant.NeedsUser, access().token(null))
    }

    @Test fun theConnectedAccountIsAskedFor() = runTest {
        google.named = { Tasks.forResult(allowed("of-ana")) }
        assertEquals("of-ana", assertIs<DriveGrant.Granted>(access().token("ana@example.com")).token)
        assertEquals(1, google.calls.size)
        google.named = { Tasks.forException(refusal(CommonStatusCodes.INVALID_ACCOUNT)) }
        assertEquals("token", assertIs<DriveGrant.Granted>(access().token("a.na@example.com")).token, "written in another way")
        // What a phone answers for an account that is no longer in it.
        google.named = { Tasks.forException(refusal(CommonStatusCodes.CANCELED)) }
        google.authorized = { Tasks.forResult(needsScreen()) }
        assertEquals(DriveGrant.NeedsUser, access().token("ana@example.com"))
        google.named = { Tasks.forException(refusal(CommonStatusCodes.NETWORK_ERROR)) }
        assertEquals(DriveGrant.Unreachable, access().token("ana@example.com"))
    }

    @Test fun googleCodesBecomeWordsOfTheApp() = runTest {
        val expected = mapOf(
            refusal(CommonStatusCodes.DEVELOPER_ERROR) to DriveGrant.NotEnabled,
            failedConnection(ConnectionResult.DEVELOPER_ERROR) to DriveGrant.NotEnabled,
            failedConnection(ConnectionResult.API_DISABLED) to DriveGrant.NotEnabled,
            failedConnection(ConnectionResult.NETWORK_ERROR) to DriveGrant.Unreachable,
            refusal(CommonStatusCodes.CANCELED) to DriveGrant.Refused,
            refusal(CommonStatusCodes.SIGN_IN_REQUIRED) to DriveGrant.NeedsUser,
            refusal(CommonStatusCodes.INVALID_ACCOUNT) to DriveGrant.NeedsUser,
            refusal(CommonStatusCodes.NETWORK_ERROR) to DriveGrant.Unreachable,
            refusal(CommonStatusCodes.INTERNAL_ERROR) to DriveGrant.Unreachable,
        )
        expected.forEach { (failure, grant) ->
            google.authorized = { Tasks.forException(failure) }
            assertEquals(grant, access().connect(), failure.message)
        }
        google.authorized = { Tasks.forException(refusal(CommonStatusCodes.CANCELED)) }
        assertEquals(DriveGrant.Unreachable, access().token(null), "nobody was asked, so nobody refused")
    }

    // Without an answer the screen that asked would wait forever.
    @Test fun whateverGoogleDoesThereIsAnAnswer() = runTest {
        google.authorized = { TaskCompletionSource<AuthorizationResult>().task }
        assertEquals(DriveGrant.Unreachable, access().connect(), "no answer in time")
        google.authorized = { Tasks.forCanceled() }
        assertEquals(DriveGrant.Unreachable, access().connect(), "cancelled by Google")
        assertEquals(DriveGrant.Unreachable, access().token(null), "cancelled by Google")
        google.authorized = { Tasks.forException(IOException("closed")) }
        assertEquals(DriveGrant.Unreachable, access().connect(), "not a status of Google")
        google.authorized = { throw UnsupportedOperationException("old services") }
        assertEquals(DriveGrant.Unreachable, access().connect(), "services too old")
    }

    @Test fun aCallerThatGaveUpStaysCancelled() = runTest {
        google.authorized = { TaskCompletionSource<AuthorizationResult>().task }
        val asking = async { access().token(null) }
        runCurrent()
        asking.cancel()
        asking.join()
        assertTrue(asking.isCancelled)
    }

    @Test fun aKnownAccountIsGivenBackByGoogleServices() = runTest {
        assertTrue(access().revoke("ana@example.com"))
        assertEquals(listOf("revokeAccess"), google.calls)
        google.revoked = { Tasks.forException(refusal(CommonStatusCodes.NETWORK_ERROR)) }
        assertFalse(access().revoke("ana@example.com"))
        google.revoked = { Tasks.forCanceled() }
        assertFalse(access().revoke("ana@example.com"))
        google.revoked = { TaskCompletionSource<Void>().task }
        assertFalse(access().revoke("ana@example.com"), "no answer in time")
    }

    // The request runs on real threads, so there is no virtual time here.
    @Test fun anUnknownAccountIsGivenBackByItsToken() = runBlocking {
        val access = access { request ->
            assertEquals("https://oauth2.googleapis.com/revoke", request.url.toString())
            assertEquals("token", assertIs<FormDataContent>(request.body).formData["token"])
            respondOk()
        }
        assertTrue(access.revoke(null))
        assertEquals(listOf("authorize", "clearToken"), google.calls)
        assertFalse(access { respondError(HttpStatusCode.BadRequest) }.revoke(null))
        assertFalse(access { throw IOException("no signal") }.revoke(null))
    }

    // With more than one account on the phone Google may only be asking which
    // one, so the permission may still be there.
    @Test fun anUnknownAccountThatNeedsThePersonIsNotCountedAsTold() = runTest {
        google.authorized = { Tasks.forResult(needsScreen()) }
        assertFalse(access().revoke(null))
    }
}

private fun engineOf(handler: MockRequestHandler) = object : HttpClientEngineFactory<MockEngineConfig> {
    override fun create(block: MockEngineConfig.() -> Unit): HttpClientEngine =
        MockEngine(MockEngineConfig().apply { block(); addHandler(handler) })
}
