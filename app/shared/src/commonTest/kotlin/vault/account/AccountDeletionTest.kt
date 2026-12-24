package vault.account

import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class AccountDeletionTest {
    @Test fun theRecordIsMarkedBeforeAskingAndErasedAfterTheAnswer() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.f.sessions.deleteAccount()
        assertEquals(1, s.deletions); s.forgotten()
        s.f.sessions.close()
    }

    @Test fun aRefusalClearsTheMarkAndTheSessionGoesOn() = runTest {
        for ((status, server) in listOf(HttpStatusCode.Conflict to "hosted_data", HttpStatusCode.TooManyRequests to "too_many_attempts")) {
            val s = DeletionServer()
            s.f.sessions.enter(identity())
            s.deletion = { refuse(status, server) }
            assertEquals(server, s.code { deleteAccount() })
            assertEquals(pair().stored(ORIGIN, DEVICE), s.f.vault.record)
            assertEquals(USER, s.f.sessions.profile().id)
            s.f.sessions.close()
        }
    }

    @Test fun aSessionThatEndedBeforeIsNotADeletedAccount() = runTest {
        for (reason in listOf(gone, ended)) {
            val s = DeletionServer()
            s.f.sessions.enter(identity())
            s.profile = gone; s.refresh = reason
            assertEquals("sign_in_required", s.code { deleteAccount() })
            assertEquals(0, s.deletions); s.forgotten()
            s.f.sessions.close()
        }
    }

    // The server looked at the account and only then found the session ended.
    @Test fun aSessionEndedWhileTheRequestWaitedIsNotADeletion() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.deletion = ended
        assertEquals("account_not_deleted", s.code { deleteAccount() })
        assertEquals(0, s.refreshes); s.forgotten()
        s.f.sessions.close()
    }

    // An access that ran out on a slow connection says nothing about the account.
    @Test fun anAccessThatRanOutIsRenewedAndTheRequestStands() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.deletion = { if (s.deletions == 1) refuse(HttpStatusCode.Unauthorized, "authentication_required") else respond("", HttpStatusCode.NoContent) }
        s.f.sessions.deleteAccount()
        assertEquals(1 to 2, s.refreshes to s.deletions); s.forgotten()
        s.f.sessions.close()
    }

    @Test fun aRefusedRequestIsDecidedByTheRenewal() = runTest {
        val unknown: Answer = { refuse(HttpStatusCode.Unauthorized, "surprise") }
        // The transport repeated a request that had already deleted the account.
        for ((renewal, code) in listOf(gone to "account_deleted", ended to "account_not_deleted", unknown to "deletion_unprovable")) {
            val s = DeletionServer()
            s.f.sessions.enter(identity())
            s.deletion = gone; s.refresh = renewal
            assertEquals(code, s.code { deleteAccount() })
            assertEquals(1, s.deletions); s.forgotten()
            s.f.sessions.close()
        }
    }

    @Test fun aServerThatContradictsItselfProvesNothing() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.deletion = gone
        assertEquals("deletion_unknown", s.code { deleteAccount() })
        assertEquals(2, s.deletions); assertEquals(true, s.marked())
        s.f.sessions.close()
    }

    @Test fun withoutNetworkNothingIsMarkedOrAsked() = runTest {
        val s = DeletionServer()
        val saved = pair().stored(ORIGIN, DEVICE)
        s.f.vault.record = saved
        s.f.ping = lost
        assertEquals("network_unavailable", s.code { deleteAccount() })
        assertEquals(saved, s.f.vault.record); assertEquals(0, s.deletions)
        s.f.sessions.close()
    }

    @Test fun aDeletionThatHappenedIsNotReportedAsAStorageFailure() = runTest {
        val s = DeletionServer()
        s.f.sessions.enter(identity())
        s.f.vault.failErase = true
        s.f.sessions.deleteAccount()
        assertEquals(true, s.marked())
        s.f.vault.failErase = false; s.refresh = gone
        assertEquals("account_deleted", s.code { profile() })
        s.forgotten()
        s.f.sessions.close()
    }

    @Test fun recordsOfEarlierVersionsAndMarkedOnesAreReadable() {
        val record = pair().stored(ORIGIN, DEVICE)
        val earlier = """{"origin":"$ORIGIN","deviceId":"$DEVICE","userId":"$USER","sessionId":"$FAMILY",""" +
            """"refreshToken":"${pair().refresh}","refreshExpiresAt":"$SESSION_END"}"""
        assertEquals(record, SessionEncoding.decode(earlier.encodeToByteArray()))
        // Unmarked records stay as an earlier version writes and reads them.
        assertEquals(earlier, SessionEncoding.encode(record).decodeToString())
        val marked = record.copy(deletionAsked = true)
        assertEquals(marked, SessionEncoding.decode(SessionEncoding.encode(marked)))
    }
}
