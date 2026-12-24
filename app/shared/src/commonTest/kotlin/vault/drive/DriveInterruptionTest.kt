package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import okio.ByteString.Companion.toByteString
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

// What somebody may do on the phone while a Report is on its way. Only
// DELETE_AND_FORGET also tells the export about what was deleted.
private enum class Tap(val act: suspend (DriveFixture) -> Unit) {
    CANCEL({ it.drive.cancel(it.inspectionId, it.report.id) }),
    DELETE_AND_FORGET({ it.session.inspectionRemoval.delete(it.inspectionId); it.drive.forget(it.inspectionId) }),
    DELETE_INSPECTION({ it.session.inspectionRemoval.delete(it.inspectionId) }),
    DELETE_REPORT({ it.session.reports.deleteReport(it.report.id) }),
    DISCONNECT({ it.drive.disconnect() }),
    ERASE({ it.session.eraseEverything.eraseAll() }),
}

class DriveInterruptionTest {
    @Test fun aTapDuringAnyRequestLeavesNothingFalse() = driveTest { f ->
        val (requests, complete) = f.completeSending()
        for (tap in Tap.entries) for (at in 0 until requests) {
            val moment = "$tap at $at"
            f.google.items.clear()
            f.drive.disconnect()
            f.conclude()
            f.drive.connect()
            f.save()
            runWhile(f, at) { tap.act(f) }
            // A file deleted while it was being read looks like a lost connection.
            assertEquals(DriveRun.DONE, f.drive.run(), moment)
            if (tap != Tap.CANCEL && tap != Tap.DELETE_REPORT) assertEquals(DriveCopy.None, f.copy(), moment)
            assertEquals(tap != Tap.DISCONNECT && tap != Tap.ERASE, f.drive.settings.value.connected, moment)
            if (tap == Tap.ERASE) assertFalse(f.fs.exists(f.stateFile), moment)
            if (tap == Tap.CANCEL) {
                f.assertTrueCopy(moment)
                f.save()
                assertEquals(DriveRun.DONE, f.drive.run(), moment)
                assertEquals(complete, f.google.tree(), moment)
                assertEquals(complete.size, f.google.items.size, moment)
            }
        }
    }

    @Test fun aFolderLostDuringAnyRequestIsMadeAgain() = driveTest { f ->
        val (requests, complete) = f.completeSending()
        for (name in listOf("Habimetria", "Fotos")) for (forever in listOf(false, true)) for (at in 0 until requests) {
            val moment = "$name at $at, forever $forever"
            f.google.items.clear()
            f.drive.disconnect()
            f.drive.connect()
            f.save()
            runWhile(f, at) {
                val lost = f.google.items.values.firstOrNull { it.name == name }
                if (forever) lost?.let(f.google::deleteForever) else lost?.trashed = true
            }
            assertIs<DriveCopy.Saved>(f.copy(), moment)
            // The last request cannot notice; the next tap does.
            f.save()
            assertEquals(DriveRun.DONE, f.drive.run(), moment)
            assertEquals(complete, f.google.tree(), moment)
        }
    }

    // The answer still comes back after the tap, as it does in real life.
    private suspend fun TestScope.runWhile(f: DriveFixture, at: Int, act: suspend () -> Unit) {
        val first = f.google.calls.size
        val reached = CompletableDeferred<Unit>()
        val done = launch { reached.await(); act() }
        f.google.onCall = { if (f.google.calls.size - 1 - first == at) { reached.complete(Unit); done.join() }; null }
        async { f.drive.run() }.await()
        done.join()
        f.google.onCall = { null }
    }

    private suspend fun DriveFixture.completeSending(): Pair<Int, List<String>> {
        val before = google.calls.size
        save()
        drive.run()
        return google.calls.size - before to google.tree()
    }

    private suspend fun DriveFixture.assertTrueCopy(moment: String) {
        val saved = copy() as? DriveCopy.Saved ?: return
        assertEquals(DriveContents.PDF, saved.contents, moment)
        val stored = fs.read(session.reports.pdfPath(report.id).toPath()) { readByteString() }
        assertEquals(stored, google.items.values.single { it.name.endsWith(".pdf") }.bytes?.toByteString(), moment)
    }
}
