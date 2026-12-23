package vault.local

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val fs = FileSystem.SYSTEM

// Start, one empty segment-free scan and the end marker.
private val jpeg = intArrayOf(
    0xFF, 0xD8, 0xFF, 0xDA, 0x00, 0x02, 0x11, 0x22, 0x33, 0xFF, 0xD9,
).map(Int::toByte).toByteArray()

private suspend fun withDraft(name: String, block: suspend (LocalSession, String, String) -> Unit) {
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-intake-$name").toString()
    fs.deleteRecursively(dir.toPath())
    fs.createDirectories(dir.toPath())
    val session = openLocalSession(dir)
    val repo = session.repository
    val inspection = repo.createInspection(repo.createTenancy(repo.createProperty("Rua A, 1").id).id).id
    try {
        block(session, inspection, repo.addRoom(inspection, "Sala").id)
    } finally {
        session.close()
    }
}

private fun capture(owner: String, room: String?, id: String = "ev_1") = PendingCapture(
    photoId = id, target = CaptureTarget.INSPECTION, ownerId = owner, roomId = room,
    category = ShotCategory.FLOOR.name, startedAtDevice = "2026-12-23T10:00:00Z",
)

private fun PendingCaptures.shoot(capture: PendingCapture, bytes: ByteArray) {
    begin(capture)
    fs.write(photoPath(capture.photoId).toPath()) { write(bytes) }
}

class PhotoIntakeTest {

    @Test
    fun photoTakenBeforeTheProcessDiedIsFiledOnNextStart() = runTest {
        withDraft("recover") { session, inspection, room ->
            session.intake.pending.shoot(capture(inspection, room), jpeg)

            val recovered = session.intake.recover().single()
            assertTrue(recovered.stored)
            assertEquals("Sala", recovered.roomLabel)
            val evidence = session.repository.evidencesFor(inspection).single()
            assertEquals("ev_1", evidence.id)
            assertEquals(ShotCategory.FLOOR.name, evidence.shotCategory)
            assertEquals(LocationStatus.UNAVAILABLE.name, evidence.locationStatus)
            assertTrue(session.originals.readOriginal("ev_1").contentEquals(jpeg))
            assertTrue(session.intake.pending.list().isEmpty())
            assertTrue(session.intake.recover().isEmpty())
            assertEquals(1, session.repository.evidencesFor(inspection).size)
        }
    }

    @Test
    fun originalWrittenWithoutItsRowIsNotALockout() = runTest {
        withDraft("half") { session, inspection, room ->
            session.intake.pending.shoot(capture(inspection, room), jpeg)
            session.originals.storeOriginal("ev_1", jpeg)
            assertTrue(session.intake.recover().single().stored)
            assertEquals(1, session.repository.evidencesFor(inspection).size)
        }
    }

    @Test
    fun rowAlreadyWrittenOnlyClearsTheRecord() = runTest {
        withDraft("filed") { session, inspection, room ->
            val shot = capture(inspection, room)
            session.intake.pending.shoot(shot, jpeg)
            session.intake.store(shot, jpeg, location = null)
            session.intake.pending.shoot(shot, jpeg)
            assertTrue(session.intake.recover().isEmpty())
            assertTrue(session.intake.pending.list().isEmpty())
            assertEquals(1, session.repository.evidencesFor(inspection).size)
        }
    }

    @Test
    fun cancelledTruncatedOrOrphanShotsLeaveNothingBehind() = runTest {
        withDraft("drop") { session, inspection, room ->
            session.intake.pending.begin(capture(inspection, room, "ev_empty"))
            session.intake.pending.shoot(capture(inspection, room, "ev_cut"), jpeg.copyOf(jpeg.size - 2))
            session.intake.pending.shoot(capture("ins_gone", room, "ev_gone"), jpeg)
            assertTrue(session.intake.recover().isEmpty())
            assertTrue(session.intake.pending.list().isEmpty())
            assertNull(session.intake.pending.readPhoto("ev_gone"))
            assertTrue(session.repository.evidencesFor(inspection).isEmpty())
        }
    }

    @Test
    fun sealedInspectionKeepsThePhotoAndReportsIt() = runTest {
        withDraft("sealed") { session, inspection, room ->
            session.intake.pending.shoot(capture(inspection, room), jpeg)
            val row = session.db.inspectionDao().get(inspection)!!
            session.db.inspectionDao().update(row.copy(status = STATUS_SEALED))
            assertFalse(session.intake.recover().single().stored)
            assertTrue(session.intake.pending.readPhoto("ev_1")!!.contentEquals(jpeg))
            assertFalse(fs.exists(session.originals.originalPath("ev_1").toPath()))
        }
    }

    @Test
    fun failedRowLeavesNoOriginalBehind() = runTest {
        withDraft("rollback") { session, inspection, _ ->
            val shot = capture(inspection, room = "room_gone")
            session.intake.pending.shoot(shot, jpeg)
            assertFailsWith<Exception> { session.intake.store(shot, jpeg, location = null) }
            assertFalse(fs.exists(session.originals.originalPath("ev_1").toPath()))
            assertTrue(session.intake.pending.readPhoto("ev_1") != null)
        }
    }

    // Cancelling between the commit and its answer used to delete the
    // original of a stored row. A copied shot is now always filed.
    @Test
    fun leavingWhileAShotIsFiledNeverSeparatesRowAndOriginal() = runTest {
        withDraft("left") { session, inspection, room ->
            val shot = capture(inspection, room)
            session.intake.pending.shoot(shot, jpeg)
            val release = CompletableDeferred<Unit>()
            val writer = launch(start = CoroutineStart.UNDISPATCHED) { localWrite { release.await() } }
            val filing = launch(start = CoroutineStart.UNDISPATCHED) { session.intake.store(shot, jpeg, location = null) }
            filing.cancel()
            release.complete(Unit)
            filing.join()
            writer.join()
            assertEquals("ev_1", session.repository.evidencesFor(inspection).single().id)
            assertTrue(session.originals.readOriginal("ev_1").contentEquals(jpeg))
            assertTrue(session.intake.pending.list().isEmpty())
        }
    }

    @Test
    fun occurrencePhotosRecoverToo() = runTest {
        withDraft("occurrence") { session, inspection, _ ->
            val property = session.occurrences.propertyForInspection(inspection)
            val occurrence = session.occurrences.createOccurrence(property, "Vazamento", null)
            session.intake.pending.shoot(
                PendingCapture("att_1", CaptureTarget.OCCURRENCE, occurrence.id, startedAtDevice = "2026-12-23T10:00:00Z"),
                jpeg,
            )
            assertTrue(session.intake.recover().single().stored)
            assertEquals("att_1", session.occurrences.attachmentsFor(occurrence.id).single().id)
        }
    }

    @Test
    fun endMarkerInsideTheThumbnailDoesNotCount() {
        val thumbnail = intArrayOf(0xFF, 0xD8, 0xFF, 0xE1, 0x00, 0x04, 0xFF, 0xD9).map(Int::toByte).toByteArray()
        val scan = jpeg.copyOfRange(2, jpeg.size)
        assertTrue(isCompleteJpeg(thumbnail + scan))
        assertFalse(isCompleteJpeg(thumbnail + scan.copyOf(scan.size - 2)))
        assertFalse(isCompleteJpeg(thumbnail))
        assertTrue(isCompleteJpeg(jpeg + byteArrayOf(1, 2, 3)))
    }
}
