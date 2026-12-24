package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.*
import kotlin.time.Duration.Companion.days

class OfflineSessionTest {
    @Test fun withoutNetworkTheSavedSessionStaysAndWorksLater() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair(1) }
        val saved = pair().stored(ORIGIN, DEVICE)
        f.vault.record = saved
        val answer = f.ping
        f.ping = { throw IllegalStateException("sensitive transport detail") }
        repeat(2) { assertEquals("network_unavailable", assertFailsWith<SessionFailure> { f.sessions.profile() }.code) }
        assertEquals(saved, f.vault.record); assertEquals(0, calls); assertEquals(2, f.pings)
        f.ping = answer
        assertEquals(pair(1).access, f.sessions.accessToken())
        assertEquals(1, calls)
        f.sessions.close()
    }

    @Test fun aServiceThatIsDownDoesNotSpendTheSecretEither() = runTest {
        for (status in listOf(HttpStatusCode.BadGateway, HttpStatusCode.TooManyRequests, HttpStatusCode.Unauthorized)) {
            var calls = 0
            val f = SessionFixture { calls++; respondPair(1) }
            val saved = pair().stored(ORIGIN, DEVICE)
            f.vault.record = saved
            f.ping = { respond("", status) }
            assertEquals("service_unavailable", assertFailsWith<SessionFailure> { f.sessions.accessToken() }.code)
            assertEquals(saved, f.vault.record); assertEquals(0, calls)
            f.sessions.close()
        }
    }

    @Test fun aSessionPastItsTimeIsReportedWithoutNetworkAndKept() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair(1) }
        val saved = pair().stored(ORIGIN, DEVICE)
        f.vault.record = saved
        f.now += 10.days
        assertEquals("sign_in_required", assertFailsWith<SessionFailure> { f.sessions.accessToken() }.code)
        assertEquals(0, calls); assertEquals(0, f.pings); assertEquals(saved, f.vault.record)
        // The clock of the phone was wrong: nothing was lost.
        f.now -= 1.days
        assertEquals(pair(1).access, f.sessions.accessToken())
        f.sessions.close()
    }

    @Test fun anUnreadableEndIsLeftToTheServer() = runTest {
        val f = SessionFixture { respondPair(1) }
        f.vault.record = pair().stored(ORIGIN, DEVICE).copy(refreshExpiresAt = "soon")
        assertEquals(pair(1).access, f.sessions.accessToken())
        f.sessions.close()
    }

    @Test fun theLimitAnswersBeforeTheSecretIsSpent() = runTest {
        val f = SessionFixture { refuse(HttpStatusCode.TooManyRequests, "too_many_attempts") }
        val saved = pair().stored(ORIGIN, DEVICE)
        f.vault.record = saved
        assertEquals("too_many_attempts", assertFailsWith<SessionFailure> { f.sessions.accessToken() }.code)
        assertEquals(saved, f.vault.record)
        f.sessions.close()
    }

    @Test fun aCachedAccessNeedsNoQuestion() = runTest {
        val f = SessionFixture { respondPair() }
        f.sessions.enter(identity())
        assertEquals(pair().access, f.sessions.accessToken())
        assertEquals(0, f.pings)
        f.sessions.close()
    }
}
