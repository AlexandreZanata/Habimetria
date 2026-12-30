package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DriveWorkerTest {
    @Test fun aColdLaunchChecksTheQueueWithoutReachingGoogle() = driveTest { f ->
        f.drive.setWifiOnly(true)
        f.save()
        f.schedule.cancel()
        f.restart()
        val before = f.google.calls.size
        val inspected = mutableListOf<Boolean>()
        val worker = DriveWorker(this, f.drive, { inspected += it }, { error("unexpected run") })
        val check = worker.inspectQueue()
        assertSame(check, worker.inspectQueue())
        check.join()
        assertEquals(listOf(true), inspected)
        assertEquals(true, f.schedule.wifiOnly)
        assertEquals(before, f.google.calls.size)
    }

    @Test fun expirationLeavesOneResumableCopyAndNoStaleCompletion() = driveTest { f ->
        f.save()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        f.google.onCall = {
            if (it.kind == CallKind.BYTES) {
                started.complete(Unit)
                release.await()
            }
            null
        }
        val retries = mutableListOf<Boolean>()
        val worker = DriveWorker(this, f.drive, {}, { retries += it })
        val first = worker.startSending()
        started.await()
        assertSame(first, worker.startSending())
        worker.stopSending()
        release.complete(Unit)
        first.join()
        assertTrue(retries.isEmpty())
        assertIs<DriveCopy.Waiting>(f.copy())

        worker.startSending().join()
        assertEquals(listOf(false), retries)
        assertIs<DriveCopy.Saved>(f.copy())
        assertEquals(4, f.google.items.values.count { it.bytes != null })
    }

    @Test fun aPassingFailureRetriesButLostPermissionWaitsForTheUser() = driveTest { f ->
        f.save()
        val retries = mutableListOf<Boolean>()
        val worker = DriveWorker(this, f.drive, {}, { retries += it })
        f.access.grant = { DriveGrant.Unreachable }
        worker.startSending().join()
        assertIs<DriveCopy.Waiting>(f.copy())
        f.access.grant = { DriveGrant.NeedsUser }
        worker.startSending().join()
        assertEquals(DriveProblem.RECONNECT, assertIs<DriveCopy.Stopped>(f.copy()).problem)
        assertEquals(listOf(true, false), retries)
    }

    @Test fun aStaleWakeupAfterErasureHasNothingToSend() = driveTest { f ->
        f.save()
        f.drive.disconnect()
        f.session.eraseEverything.eraseAll()
        f.restart()
        val before = f.google.calls.size
        for (export in listOf(f.drive, null)) {
            val worker = DriveWorker(this, export, { assertTrue(it) }, { assertEquals(false, it) })
            worker.inspectQueue().join()
            worker.startSending().join()
            assertEquals(null, f.schedule.wifiOnly)
            assertEquals(before, f.google.calls.size)
        }
    }
}
