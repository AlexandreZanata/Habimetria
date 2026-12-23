package vault.ui.account

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.SessionFailure
import vault.account.SessionVault
import vault.account.StoredSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Saved credentials that cannot be used must never close the screen: the
// user can always erase them and sign in again.
class AccountStateTest {
    @Test
    fun unreadableCredentialsCanBeErasedAndTheScreenOpens() =
        erasingOpensTheScreen(FakeVault(failure = SessionFailure("storage_unavailable")))

    @Test
    fun credentialsOfAnotherServiceCanBeErasedAndTheScreenOpens() = erasingOpensTheScreen(
        FakeVault(saved = StoredSession("https://other.example", "dev", "user", "session", null, "2027-01-01T00:00:00Z")),
    )

    @Test
    fun aServiceThatFailsIsNotAnAppWithoutAccount() {
        assertEquals(AccountStrings.unavailable, AccountStrings.error("insecure_origin"))
        assertTrue(AccountStrings.error("service_unavailable") != AccountStrings.unavailable)
    }

    private fun erasingOpensTheScreen(vault: FakeVault) {
        val state = AccountState(sessions(vault), CoroutineScope(Dispatchers.Unconfined))
        state.open()
        assertFalse(state.opened)
        assertNotNull(state.error)
        assertTrue(state.canForget)
        state.forgetCredentials()
        assertTrue(state.opened)
        assertFalse(state.canForget)
        assertNull(state.error)
        assertEquals(AccountStrings.credentialsForgotten, state.message)
    }

    private fun sessions(vault: SessionVault) =
        AccountSessions(AccountApi("https://account.example", NoNetwork), vault, { "dev" }, "android", "Phone")

    private class FakeVault(private var saved: StoredSession? = null, private var failure: SessionFailure? = null) : SessionVault {
        override suspend fun read(): StoredSession? = failure?.let { throw it } ?: saved

        override suspend fun compareAndSet(expected: StoredSession?, updated: StoredSession?): Boolean = error("not used")

        override suspend fun erase() {
            saved = null
            failure = null
        }
    }

    private object NoNetwork : HttpClientEngineFactory<HttpClientEngineConfig> {
        override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine = error("not used")
    }
}
