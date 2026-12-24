package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import io.ktor.http.content.TextContent
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.*
import kotlin.time.Duration.Companion.days

class AccountEntryTest {
    @Test fun theProofAndThePhoneGoOnceInTheBodyAndTheSessionIsSaved() = runTest {
        val bodies = mutableListOf<String>()
        val f = SessionFixture { request ->
            assertEquals(ContentType.Application.Json, request.body.contentType?.withoutParameters())
            assertNull(request.headers[HttpHeaders.Authorization]); assertNull(request.headers[HttpHeaders.Cookie])
            bodies.add((request.body as TextContent).text); respondPair()
        }
        f.sessions.enter(identity())
        // The server refuses unknown fields: exactly these.
        assertEquals(
            Json.parseToJsonElement("""{"id_token":"fixture.identity.token","nonce":"${"N".repeat(43)}",
                "device":{"id":"$DEVICE","platform":"android","label":"Fixture phone"}}"""),
            Json.parseToJsonElement(bodies.single()),
        )
        assertEquals(pair().stored(ORIGIN, DEVICE), f.vault.record)
        assertEquals(USER, f.sessions.currentUser.value); assertEquals(FAMILY, f.sessions.currentSession.value)
        f.sessions.close()
    }

    @Test fun refusalsKeepTheirMeaningAndSaveNothing() = runTest {
        for ((status, server, expected) in listOf(
            Triple(HttpStatusCode.Conflict, "email_in_use", "email_in_use"),
            Triple(HttpStatusCode.Conflict, "session_limit", "session_limit"),
            Triple(HttpStatusCode.Unauthorized, "authentication_required", "authentication_required"),
            Triple(HttpStatusCode.TooManyRequests, "too_many_attempts", "too_many_attempts"),
            Triple(HttpStatusCode.ServiceUnavailable, "verification_unavailable", "service_unavailable"),
        )) {
            val f = SessionFixture { refuse(status, server) }
            assertEquals(expected, assertFailsWith<SessionFailure> { f.sessions.enter(identity()) }.code)
            assertNull(f.vault.record); assertNull(f.sessions.currentUser.value)
            f.sessions.close()
        }
    }

    @Test fun aLostAnswerIsNotRepeatedAndSavesNothing() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; throw IllegalStateException("sensitive transport detail") }
        assertEquals("network_unavailable", assertFailsWith<SessionFailure> { f.sessions.enter(identity()) }.code)
        assertEquals(1, calls); assertNull(f.vault.record)
        f.sessions.close()
    }

    @Test fun anImpossibleProofIsNeverSent() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair() }
        val nonce = "N".repeat(43)
        for (bad in listOf(
            GoogleAnswer.Identity("", nonce), GoogleAnswer.Identity("token", nonce + "="),
            GoogleAnswer.Identity("token", "N".repeat(42)), identity("x".repeat(5000)),
        )) assertEquals("invalid_request", assertFailsWith<SessionFailure> { f.sessions.enter(bad) }.code)
        assertEquals(0, calls)
        f.sessions.close()
    }

    @Test fun aLiveSessionIsNotReplacedAndAnEndedOneIsOnlyByANewOne() = runTest {
        var refuse = true
        val f = SessionFixture { if (refuse) refuse(HttpStatusCode.Unauthorized, "authentication_required") else respondPair(1) }
        val saved = pair().stored(ORIGIN, DEVICE)
        f.vault.record = saved
        assertEquals("already_connected", assertFailsWith<SessionFailure> { f.sessions.enter(identity()) }.code)
        f.now += 11.days
        assertEquals("authentication_required", assertFailsWith<SessionFailure> { f.sessions.enter(identity()) }.code)
        assertEquals(saved, f.vault.record)
        refuse = false
        f.sessions.enter(identity())
        assertEquals(pair(1).refresh, f.vault.record?.refreshToken)
        f.sessions.close()
    }

    @Test fun twoPlacesEnteringTogetherOpenOneSession() = runTest {
        var calls = 0
        val f = SessionFixture { calls++; respondPair() }
        val outcomes = List(2) { async { runCatching { f.sessions.enter(identity()) }.exceptionOrNull() } }.awaitAll()
        assertEquals(listOf(null, "already_connected"), outcomes.map { (it as SessionFailure?)?.code })
        assertEquals(1, calls)
        f.sessions.close()
    }

    @Test fun theLabelIsOneLineOfOneTo80Characters() {
        assertEquals("Maker Model 5", deviceLabel("  Maker\u0000 Mod\u0085el\n 5\t", "android"))
        assertEquals("x".repeat(80), deviceLabel("x".repeat(200), "android"))
        assertEquals("x".repeat(79), deviceLabel("x".repeat(79) + "\uD83D\uDCF1", "android"))
        for (empty in listOf("", " \n\u007F ")) assertEquals("ios", deviceLabel(empty, "ios"))
    }

    @Test fun theProofIsNeverPrinted() {
        val shown = identity("secret-token").toString() + GoogleNonce(ByteArray(32))
        assertFalse("secret-token" in shown); assertFalse("NNN" in shown); assertFalse("AAA" in shown)
    }
}
