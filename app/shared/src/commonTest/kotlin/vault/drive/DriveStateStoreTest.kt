package vault.drive

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Sink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DriveStateStoreTest {
    @Test fun aNewProcessFindsEverything() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        val before = f.drive.settings.value to f.copy()
        f.restart()
        assertEquals(before, f.drive.settings.value to f.copy())
        assertTrue(f.drive.hasCopy(f.inspectionId))
    }

    @Test fun anUnreadableFileMeansNotConnected() = driveTest { f ->
        f.save(DriveContents.PDF)
        f.drive.run()
        for (text in listOf("", "{", "[]", """{"connected":"maybe"}""", """{"lastContents":"VIDEO"}""")) {
            f.fs.write(f.stateFile) { writeUtf8(text) }
            f.restart()
            assertEquals(DriveSettings(), f.drive.settings.value, text)
            assertEquals(DriveCopy.None, f.copy())
            assertEquals(DriveRun.DONE, f.drive.run())
        }
        f.drive.connect()
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run())
    }

    @Test fun noSecretAndNoAddressIsEverWritten() = driveTest { f ->
        val written = mutableListOf<String>()
        f.google.onCall = { written += f.fs.read(f.stateFile) { readUtf8() }; null }
        f.save()
        f.drive.run()
        assertTrue(written.size > 10 && written.any { "id_" in it })
        written += f.fs.read(f.stateFile) { readUtf8() }
        for (text in listOf("secret-token", "session_", "upload", "Flores", "Sala", ".pdf")) {
            assertTrue(written.none { text in it }, text)
        }
        assertEquals(listOf("state.json"), f.fs.list(f.stateFile.parent!!).map { it.name })
    }

    @Test fun nothingComesBackAfterAFullErase() = driveTest { f ->
        for (told in listOf(true, false)) {
            val sending = CompletableDeferred<Unit>()
            val go = CompletableDeferred<Unit>()
            f.google.onCall = { if (it.kind == CallKind.BYTES) { sending.complete(Unit); go.await() }; null }
            f.drive.connect()
            f.save()
            val run = async { f.drive.run() }
            sending.await()
            if (told) f.drive.disconnect()
            f.session.eraseEverything.eraseAll()
            go.complete(Unit)
            assertEquals(DriveRun.DONE, run.await())
            assertFalse(f.fs.exists(f.stateFile.parent!!))
            f.restart()
            assertEquals(DriveSettings(), f.drive.settings.value)
            f.google.onCall = { null }
            f.conclude()
        }
    }

    @Test fun aFullPhoneSaysSoAndSendsNothingItCannotRemember() {
        val disk = FullDisk()
        driveTest(disk) { f ->
            f.save(DriveContents.PDF)
            disk.full = true
            assertEquals(DriveRun.RETRY, f.drive.run())
            assertEquals(emptyList(), f.google.items.keys.toList())
            assertFailsWith<IOException> { f.drive.setWifiOnly(true) }
            assertFalse(f.drive.settings.value.wifiOnly)
            disk.full = false
            assertEquals(DriveRun.DONE, f.drive.run())
            assertIs<DriveCopy.Saved>(f.copy())
            disk.full = true
            assertTrue(f.drive.disconnect(), "leaving needs no space")
            f.restart()
            assertEquals(DriveSettings(), f.drive.settings.value)
        }
    }

    @Test fun aPhoneThatFillsUpAtAnyMomentGoesOnLater() {
        val disk = FullDisk()
        driveTest(disk) { f ->
            f.save()
            disk.writes = 0
            f.drive.run()
            val complete = f.google.tree()
            val writes = disk.writes
            assertTrue(writes > 15, "$writes")
            for (at in 0 until writes) {
                f.google.items.clear()
                f.drive.disconnect()
                f.drive.connect()
                f.save()
                disk.writesLeft = at
                assertEquals(DriveRun.RETRY, f.drive.run(), "write $at")
                f.restart()
                assertIs<DriveCopy.Waiting>(f.copy(), "write $at")
                disk.writesLeft = Int.MAX_VALUE
                assertEquals(DriveRun.DONE, f.drive.run(), "write $at")
                assertEquals(complete, f.google.tree(), "write $at")
                assertEquals(complete.size, f.google.items.size, "write $at")
            }
        }
    }

    @Test fun aProblemThatCannotBeWrittenIsFoundAgain() {
        val disk = FullDisk()
        driveTest(disk) { f ->
            f.google.onCall = { if (it.kind == CallKind.START) { disk.full = true; FakeRefusal(403, "storageQuotaExceeded") } else null }
            f.save(DriveContents.PDF)
            assertEquals(DriveRun.RETRY, f.drive.run())
            assertIs<DriveCopy.Waiting>(f.copy())
            f.google.onCall = { if (it.kind == CallKind.START) FakeRefusal(403, "storageQuotaExceeded") else null }
            disk.full = false
            assertEquals(DriveRun.STOPPED, f.drive.run())
        }
    }

    @Test fun anInterruptedSwitchCannotMoveAQueueToTheNewAccount() {
        val disk = FullDisk()
        driveTest(disk) { f ->
            f.drive.disconnect()
            f.google.account = null
            f.drive.connect()
            f.save()
            f.google.permissionId = "user-2"
            disk.full = true
            assertFailsWith<IOException> { f.drive.connect() }
            disk.full = false
            f.restart()
            assertEquals(DriveRun.STOPPED, f.drive.run())
            assertEquals(emptyList(), f.google.tree())
        }
    }

    @Test fun aLegacyQueueNeedsAnIdentifiableOwner() = driveTest { f ->
        f.save(DriveContents.PDF)
        val saved = f.fs.read(f.stateFile) { readUtf8() }
        val legacy = Json.decodeFromString(DriveState.serializer(), saved).copy(permissionId = null)
        for (email in listOf(null, legacy.account)) {
            f.fs.write(f.stateFile) {
                writeUtf8(Json.encodeToString(DriveState.serializer(), legacy.copy(account = email)))
            }
            f.restart()
            if (email == null) {
                assertEquals(DriveRun.STOPPED, f.drive.run())
                assertEquals(emptyList(), f.google.tree())
            } else {
                assertEquals(DriveRun.DONE, f.drive.run())
                assertIs<DriveCopy.Saved>(f.copy())
            }
        }
    }
}

private class FullDisk : ForwardingFileSystem(FileSystem.SYSTEM) {
    var full = false
    var writes = 0
    var writesLeft = Int.MAX_VALUE

    override fun sink(file: Path, mustCreate: Boolean): Sink {
        if (full || writesLeft == 0) throw IOException("no space")
        writes++
        writesLeft--
        return super.sink(file, mustCreate)
    }
}
