package vault.drive

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private val ALL = DriveContents.PDF_AND_PHOTOS

class DriveProblemsTest {
    @Test fun aRefusedTokenIsReplacedOnce() = driveTest { f ->
        f.google.acceptsToken = { it != "secret-token-0" }
        f.save()
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(listOf("secret-token-0"), f.access.discarded)
        assertEquals(setOf(f.drive.settings.value.account), f.access.asked.toSet(), "asked for the connected account")
    }

    @Test fun aSecondRefusalAsksTheUserToConnect() = driveTest { f ->
        f.google.acceptsToken = { false }
        f.save()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(ALL, DriveProblem.RECONNECT), f.copy())
        assertEquals(2, f.google.calls.count { it.kind == CallKind.ABOUT } - 1, "one more try and no more")
        assertTrue(f.drive.settings.value.connected && f.drive.settings.value.lostPermission)
        f.restart()
        assertTrue(f.drive.settings.value.lostPermission, "still known after the app is closed")
        f.google.acceptsToken = { true }
        assertEquals(DriveConnection.CONNECTED, f.drive.connect())
        assertFalse(f.drive.settings.value.lostPermission)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertIs<DriveCopy.Saved>(f.copy())
    }

    @Test fun eachRefusalSaysWhatToDo() = driveTest { f ->
        val expected = mapOf(
            FakeRefusal(403, "storageQuotaExceeded") to DriveProblem.DRIVE_FULL,
            FakeRefusal(403, "domainPolicy") to DriveProblem.BLOCKED_BY_ADMIN,
            FakeRefusal(403, "insufficientPermissions") to DriveProblem.RECONNECT,
            FakeRefusal(400, "badRequest") to DriveProblem.REFUSED_BY_GOOGLE,
        )
        for (kind in listOf(CallKind.START, CallKind.BYTES)) for ((refusal, problem) in expected) {
            f.google.onCall = { if (it.kind == kind) refusal else null }
            f.save(DriveContents.PDF)
            assertEquals(DriveRun.STOPPED, f.drive.run())
            assertEquals(DriveCopy.Stopped(DriveContents.PDF, problem), f.copy())
            assertEquals(DriveRun.STOPPED, f.drive.run(), "nothing is tried again by itself")
        }
        f.google.onCall = { null }
        f.drive.retry(f.inspectionId, f.report.id)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(1, f.google.items.values.count { it.bytes != null })
    }

    @Test fun anUploadAddressThatEndedIsReplaced() = driveTest { f ->
        for (status in listOf(308, 404, 410, 503)) {
            var fails = true
            f.google.onCall = { call -> FakeRefusal(status, "notFound").takeIf { call.kind == CallKind.BYTES && fails }?.also { fails = false } }
            f.google.items.clear()
            f.drive.disconnect()
            f.drive.connect()
            f.save(DriveContents.PDF)
            assertEquals(DriveRun.DONE, f.drive.run(), "$status")
            assertEquals(1, f.google.items.values.count { it.bytes != null }, "$status")
        }
    }

    @Test fun aFullDriveKeepsWhatAlreadyFit() = driveTest { f ->
        f.google.onCall = { call -> FakeRefusal(403, "storageQuotaExceeded").takeIf { call.kind == CallKind.START && f.google.sent().size == 2 } }
        f.save()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(ALL, DriveProblem.DRIVE_FULL), f.copy())
        assertTrue(f.drive.hasCopy(f.inspectionId))
        f.drive.cancel(f.inspectionId, f.report.id)
        assertEquals(DriveContents.PDF, assertIs<DriveCopy.Saved>(f.copy()).contents)
    }

    @Test fun aRateLimitWaitsAndComesBackLater() = driveTest { f ->
        for (status in listOf(403, 429)) {
            f.pauses.clear()
            f.google.onCall = { if (it.kind == CallKind.START) FakeRefusal(status, "userRateLimitExceeded") else null }
            f.save()
            assertEquals(DriveRun.RETRY, f.drive.run())
            assertEquals(3, f.pauses.size)
            assertIs<DriveCopy.Waiting>(f.copy())
        }
    }

    @Test fun anotherDigestIsNeverSaved() = driveTest { f ->
        fun JsonObject.with(vararg changes: Pair<String, String>) =
            if ("size" in this) JsonObject(this + changes.associate { it.first to JsonPrimitive(it.second) }) else this
        val wrong = listOf<(JsonObject) -> JsonObject>(
            { it.with("sha256Checksum" to "0".repeat(64)) },
            { it.with("size" to "1") },
            { JsonObject(it.with("md5Checksum" to "0".repeat(32)) - "sha256Checksum") },
        )
        for (answer in wrong) {
            f.google.describe = answer
            f.save(DriveContents.PDF)
            assertEquals(DriveRun.STOPPED, f.drive.run())
            assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.REFUSED_BY_GOOGLE), f.copy())
        }
        f.google.describe = { JsonObject(it - "sha256Checksum") }
        f.drive.retry(f.inspectionId, f.report.id)
        assertEquals(DriveRun.DONE, f.drive.run(), "MD5 is enough when SHA-256 is not informed")
    }

    @Test fun withoutSizeOrDigestItIsNotSavedYet() = driveTest { f ->
        f.save(DriveContents.PDF)
        for (missing in listOf(setOf("sha256Checksum", "md5Checksum"), setOf("size"))) {
            f.google.describe = { JsonObject(it - missing) }
            assertEquals(DriveRun.RETRY, f.drive.run(), "$missing")
            assertIs<DriveCopy.Waiting>(f.copy())
        }
        f.google.describe = { it }
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(1, f.google.items.values.count { it.bytes != null })
    }

    @Test fun anAlteredPhotoStaysOnThePhone() = driveTest { f ->
        val photo = f.session.repository.evidencesFor(f.inspectionId).last()
        val path = f.session.originals.originalPath(photo.id).toPath()
        f.fs.write(path) { writeUtf8("altered") }
        f.save()
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(ALL, DriveProblem.FILE_ALTERED), f.copy())
        f.fs.delete(path)
        f.drive.retry(f.inspectionId, f.report.id)
        f.drive.run()
        assertEquals(DriveCopy.Stopped(ALL, DriveProblem.FILE_MISSING), f.copy())
        assertTrue(f.google.sent().none { it == "01 Paredes.jpg" })
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.DONE, f.drive.run(), "the PDF alone is still fine")
    }

    @Test fun anAlteredPdfNeverLeaves() = driveTest { f ->
        val pdf = f.session.reports.pdfPath(f.report.id).toPath()
        val original = f.fs.read(pdf) { readByteArray() }
        f.fs.write(pdf) { writeUtf8("altered") }
        f.save(DriveContents.PDF)
        assertEquals(DriveRun.STOPPED, f.drive.run())
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.FILE_ALTERED), f.copy())
        f.fs.write(pdf) { write(original) }
        f.fs.write(f.session.reports.receiptPath(f.report.id).toPath()) { writeUtf8("{}") }
        f.drive.retry(f.inspectionId, f.report.id)
        f.drive.run()
        assertEquals(DriveCopy.Stopped(DriveContents.PDF, DriveProblem.FILE_ALTERED), f.copy(), "the receipt counts too")
        assertEquals(emptyList(), f.google.sent())
    }

    @Test fun aDeletedReportLeavesTheQueue() = driveTest { f ->
        val second = f.newVersion()
        f.save(DriveContents.PDF, second)
        f.save(DriveContents.PDF)
        f.session.reports.deleteReport(second.id)
        assertEquals(DriveRun.DONE, f.drive.run())
        assertEquals(DriveCopy.None, f.copy(second))
        assertIs<DriveCopy.Saved>(f.copy())
    }
}
