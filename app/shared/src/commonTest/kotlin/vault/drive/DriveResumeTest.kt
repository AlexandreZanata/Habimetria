package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

// One way of losing a request, and everything after it, in one run.
private enum class Cut { NEVER_ARRIVED, ANSWER_LOST, PROCESS_ENDED }

class DriveResumeTest {
    @Test fun anyInterruptionGoesOnWithoutDuplicates() = driveTest { f ->
        val before = f.google.calls.size
        f.save()
        f.drive.run()
        val complete = f.google.tree()
        val requests = f.google.calls.size - before
        for (cut in Cut.entries) for (at in 0 until requests) {
            f.startOver()
            f.interrupt(this, cut, at)
            assertIs<DriveCopy.Waiting>(f.copy(), "$cut at $at")
            f.restart()
            assertEquals(DriveRun.DONE, f.drive.run(), "$cut at $at")
            assertEquals(complete, f.google.tree(), "$cut at $at")
            assertEquals(complete.size, f.google.items.size, "$cut at $at")
            assertIs<DriveCopy.Saved>(f.copy(), "$cut at $at")
        }
    }

    @Test fun shortWaitsHelpWithoutAnotherRun() = driveTest { f ->
        var failures = 3
        f.google.onCall = { if (it.kind == CallKind.BYTES && failures-- > 0) FakeRefusal(503, "backendError") else null }
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(3, f.pauses.size)
        assertTrue(f.pauses[0] in 1_000..2_000 && f.pauses[1] in 2_000..3_000 && f.pauses[2] in 4_000..5_000, "${f.pauses}")
    }

    @Test fun withoutSignalItWaits() = driveTest { f ->
        f.google.onCall = { throw IOException("no signal") }
        f.save()
        assertEquals(DriveRun.RETRY, f.drive.run())
        assertEquals(DriveCopy.Waiting(DriveContents.PDF_AND_PHOTOS, wifiOnly = false), f.copy())
    }

    @Test fun anIdInUseByAnotherFileIsNeverTakenAsSaved() = driveTest { f ->
        f.google.losesAnswer = { f.google.sent().isNotEmpty() }
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.RETRY, f.drive.run())
        val pdf = f.google.items.values.single { it.bytes != null }
        f.google.items[pdf.id] = FakeItem(pdf.id, pdf.name, pdf.mime, pdf.parent, "other".encodeToByteArray())
        f.google.losesAnswer = { false }
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.REFUSED_BY_GOOGLE), f.copy())
    }

    private suspend fun DriveFixture.startOver() {
        google.onCall = { null }
        google.losesAnswer = { false }
        google.items.clear()
        drive.disconnect()
        drive.connect()
        save()
    }

    private suspend fun DriveFixture.interrupt(scope: CoroutineScope, cut: Cut, at: Int) {
        val first = google.calls.size
        val reached = { google.calls.size - 1 - first >= at }
        when (cut) {
            Cut.NEVER_ARRIVED -> google.onCall = { if (reached()) throw IOException("no signal") else null }
            Cut.ANSWER_LOST -> google.losesAnswer = { reached() }
            Cut.PROCESS_ENDED -> {
                val here = CompletableDeferred<Unit>()
                google.onCall = { if (reached()) { here.complete(Unit); awaitCancellation() } else null }
                val run = scope.launch { drive.run() }
                here.await()
                run.cancelAndJoin()
            }
        }
        if (cut != Cut.PROCESS_ENDED) assertEquals(DriveRun.RETRY, drive.run(), "$cut at $at")
        google.onCall = { null }
        google.losesAnswer = { false }
    }
}
