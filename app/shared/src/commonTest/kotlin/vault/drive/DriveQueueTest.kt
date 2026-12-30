package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.withTimeout
import vault.local.localWrite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DriveQueueTest {
    // Runs until the second photo hangs on its way, then lets the test act.
    private suspend fun TestScope.whileSending(f: DriveFixture, act: suspend () -> Unit): Deferred<DriveRun> {
        val hanging = CompletableDeferred<Unit>()
        f.google.onCall = { call ->
            if (call.kind == CallKind.BYTES && f.google.sent().size == 3) { hanging.complete(Unit); awaitCancellation() }
            null
        }
        f.save()
        val run = async { f.drive.run() }
        hanging.await()
        assertEquals(DriveCopy.Sending(DriveContents.PDF_AND_PHOTOS, sent = 2, total = 4), f.copy())
        act()
        f.google.onCall = { null }
        return run
    }

    @Test fun cancelStopsAndKeepsWhatWasConfirmed() = driveTest { f ->
        val run = whileSending(f) { f.drive.cancel(f.inspectionId, f.report.id) }
        assertEquals(DriveRun.DONE, run.await())
        assertEquals(null, f.schedule.wifiOnly)
        assertEquals(DriveContents.PDF, assertIs<DriveCopy.Saved>(f.copy()).contents)
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(4, f.google.items.values.count { it.bytes != null }, "nothing twice")
    }

    @Test fun cancelBeforeTheFirstFileLeavesNothing() = driveTest { f ->
        f.save()
        f.drive.cancel(f.inspectionId, f.report.id)
        assertEquals(DriveCopy.None, f.copy())
        assertEquals(DriveRun.DONE, f.drive.run())
        assertFalse(f.drive.hasCopy(f.inspectionId))
        assertEquals(emptyList(), f.google.tree())
    }

    @Test fun aDeletedInspectionIsForgottenWhileSending() = driveTest { f ->
        val run = whileSending(f) {
            assertTrue(f.drive.hasCopy(f.inspectionId))
            f.session.inspectionRemoval.delete(f.inspectionId)
            f.drive.forget(f.inspectionId)
        }
        assertEquals(DriveRun.DONE, run.await())
        assertFalse(f.drive.hasCopy(f.inspectionId))
        assertFalse(f.fs.read(f.stateFile) { readUtf8() }.contains(f.inspectionId))
        assertEquals(2, f.google.items.values.count { it.bytes != null }, "the Drive is not touched")
    }

    @Test fun anInspectionDeletedWithoutTellingLeavesTheQueue() = driveTest { f ->
        f.save()
        f.session.inspectionRemoval.delete(f.inspectionId)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(DriveCopy.None, f.copy())
        assertEquals(emptyList(), f.google.sent())
    }

    @Test fun disconnectingStopsAndForgetsTheAccount() = driveTest { f ->
        f.drive.setWifiOnly(true)
        val run = whileSending(f) { assertTrue(f.drive.disconnect()) }
        assertEquals(DriveRun.DONE, run.await())
        assertEquals(listOf<String?>("ana@example.test"), f.access.revoked)
        val left = DriveSettings(wifiOnly = true, lastContents = DriveContents.PDF_AND_PHOTOS)
        assertEquals(left, f.drive.settings.value)
        f.restart()
        assertEquals(left, f.drive.settings.value)
        assertEquals(DriveCopy.None, f.copy())
        f.access.revokes = false
        f.drive.connect()
        assertFalse(f.drive.disconnect())
        assertFalse(f.drive.settings.value.connected)
    }

    @Test fun nothingOfOneAccountContinuesInAnother() = driveTest { f ->
        val run = whileSending(f) {
            f.drive.disconnect()
            f.google.account = "bia@example.test"
            f.google.permissionId = "user-2"
            f.drive.connect()
        }
        assertEquals(DriveRun.DONE, run.await())
        assertEquals(DriveCopy.None, f.copy())
        val before = f.google.items.keys.toSet()
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(10, f.google.items.keys.count { it !in before }, "new folders, new files, new IDs")
    }

    @Test fun reconnectingWithAnotherAccountAsksAgain() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.google.account = "bia@example.test"
        f.google.permissionId = "user-2"
        assertEquals(DriveRun.STOPPED, f.drive.run(), "the phone answered for somebody else")
        assertEquals(emptyList(), f.google.items.keys.toList())
        f.drive.connect()
        assertEquals("bia@example.test", f.drive.settings.value.account)
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.RECONNECT, needsConfirmation = true), f.copy())
        f.drive.retry(f.inspectionId, f.report.id)
        assertEquals(DriveRun.DONE, f.drive.run())
    }

    @Test fun aTokenOfAnotherAccountNeverCarriesTheRest() = driveTest { f ->
        f.google.onCall = { call ->
            if (call.kind == CallKind.START && f.google.sent().size == 2) {
                f.google.acceptsToken = { it != "secret-token-0" }
                f.google.account = "bia@example.test"
                f.google.permissionId = "user-2"
            }
            null
        }
        f.save()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(DriveContents.PDF_AND_PHOTOS, DriveProblem.RECONNECT), f.copy())
        assertEquals(2, f.google.sent().size)
        assertEquals(1, f.google.items.values.count { it.name == "Habimetria" }, "nothing in the other Drive")
    }

    @Test fun theVaultStaysFreeDuringEveryRequest() = driveTest { f ->
        f.google.onCall = { withTimeout(5_000) { localWrite { } }; null }
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
    }

    @Test fun aSecondRunWaitsForTheFirst() = driveTest { f ->
        val go = CompletableDeferred<Unit>()
        f.google.onCall = { if (it.kind == CallKind.BYTES) go.await(); null }
        f.save()
        val runs = List(3) { async { f.drive.run() } }
        f.drive.copy(f.inspectionId, f.report.id).first { it is DriveCopy.Sending && it.sent == 0 }
        go.complete(Unit)
        assertEquals(List(3) { DriveRun.DONE }, runs.map { it.await() })
        assertEquals(4, f.google.sent().size)
    }

    @Test fun eachReportEndsByItself() = driveTest { f ->
        val second = f.newVersion()
        f.save(DriveContents.PDF)
        f.save(DriveContents.PDF, second)
        f.google.onCall = { call -> FakeRefusal(400, "badRequest").takeIf { call.kind == CallKind.START && "v2" !in call.name } }
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertIs<DriveCopy.Stopped>(f.copy())
        assertIs<DriveCopy.Saved>(f.copy(second))
    }
}
