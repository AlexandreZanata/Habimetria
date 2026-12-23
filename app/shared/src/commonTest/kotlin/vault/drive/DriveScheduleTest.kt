package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class DriveScheduleTest {
    @Test fun theNetworkAskedForFollowsTheOption() = driveTest { f ->
        f.drive.setWifiOnly(true)
        assertEquals(null, f.schedule.wifiOnly, "nothing to send")
        f.save()
        assertEquals(true, f.schedule.wifiOnly)
        f.drive.setWifiOnly(false)
        assertEquals(false, f.schedule.wifiOnly)
    }

    @Test fun aLostRequestIsMadeAgainOnlyWhileSomethingWaits() = driveTest { f ->
        f.restart()
        f.drive.requestWaiting()
        assertEquals(null, f.schedule.wifiOnly, "nothing to send")
        f.save()
        f.schedule.cancel()
        f.restart()
        f.drive.requestWaiting()
        assertEquals(false, f.schedule.wifiOnly)
        f.drive.run()
        f.schedule.cancel()
        f.drive.requestWaiting()
        assertEquals(null, f.schedule.wifiOnly, "everything was sent")
    }

    @Test fun aSecondTapDoesNotStartTheSendingOver() = driveTest { f ->
        val sending = CompletableDeferred<Unit>()
        val go = CompletableDeferred<Unit>()
        f.google.onCall = { if (it.kind == CallKind.BYTES) { sending.complete(Unit); go.await() }; null }
        f.save()
        val run = async { f.drive.run() }
        sending.await()
        f.save()
        f.drive.connect()
        assertEquals(1, f.schedule.requests)
        go.complete(Unit)
        assertEquals(DriveRun.DONE, run.await())
        assertEquals(4, f.google.sent().size)
    }

    @Test fun aCancelNeverTakesAwayWhatWasAskedAfterIt() = driveTest { f ->
        val second = f.newVersion()
        val cancelling = CompletableDeferred<Unit>()
        f.save(DriveContents.PDF)
        f.schedule.beforeCancel = {
            cancelling.complete(Unit)
            // Long enough for the other tap to overtake, if it could.
            val start = TimeSource.Monotonic.markNow()
            while (start.elapsedNow() < 300.milliseconds) Unit
        }
        val cancel = async(Dispatchers.Default) { f.drive.cancel(f.inspectionId, f.report.id) }
        cancelling.await()
        f.save(DriveContents.PDF, second)
        cancel.await()
        assertEquals(false, f.schedule.wifiOnly, "the second Report still waits")
    }
}
