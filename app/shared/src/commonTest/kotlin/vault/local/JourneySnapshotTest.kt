package vault.local

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.findings.FindingPreset
import vault.local.db.LocalRoom
import vault.local.db.localDatabaseBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private var journeySeq = 0

private fun journeySession(): LocalSession {
    journeySeq++
    val fs = FileSystem.SYSTEM
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-journey-$journeySeq").toString()
    fs.deleteRecursively(dir.toPath())
    fs.createDirectories(dir.toPath())
    return LocalSession(localDatabaseBuilder("$dir/vault.db").build(), dir, SyncMode.LOCAL_ONLY, fs)
}

private suspend fun LocalSession.draft(): String =
    repository.createInspection(repository.createTenancy(repository.createProperty("Rua A, 1").id).id).id

private suspend fun LocalSession.photo(inspectionId: String, roomId: String?, category: ShotCategory?) =
    repository.recordEvidence(
        inspectionId, roomId, "ev.bin", "image/jpeg", 10, "aa".repeat(32), shotCategory = category,
    )

private fun progress(id: String, vararg missing: ShotCategory) = RoomProgress(
    room = LocalRoom(id, "i1", "k_$id", id, 0, ""),
    photoCount = 0, findingCount = 0, covered = emptyMap(), notApplicable = emptySet(),
    missing = missing.toList(), preview = null,
)

class JourneySnapshotTest {

    @Test
    fun nextShotFollowsRoomOrderThenChecklistOrder() = runTest {
        val session = journeySession()
        val repo = session.repository
        val inspection = session.draft()
        assertEquals(JourneyStep.PROPERTY, session.journey.snapshot(inspection)!!.step)

        val sala = repo.addRoom(inspection, "Sala")
        val cozinha = repo.addRoom(inspection, "Cozinha")
        var snapshot = session.journey.snapshot(inspection)!!
        assertEquals(JourneyStep.PHOTOS, snapshot.step)
        assertEquals(sala.id to ShotCategory.OVERVIEW, snapshot.nextRoomId to snapshot.nextCategory)

        // Out of order capture: the earliest gap comes back, not the next row.
        session.photo(inspection, sala.id, ShotCategory.OVERVIEW)
        session.photo(inspection, sala.id, ShotCategory.OPENINGS)
        snapshot = session.journey.snapshot(inspection)!!
        assertEquals(sala.id to ShotCategory.WALLS, snapshot.nextRoomId to snapshot.nextCategory)

        repo.setRoomNotApplicable(sala.id, setOf(ShotCategory.WALLS, ShotCategory.FLOOR, ShotCategory.CEILING))
        snapshot = session.journey.snapshot(inspection)!!
        assertEquals(cozinha.id to ShotCategory.OVERVIEW, snapshot.nextRoomId to snapshot.nextCategory)

        ShotCategory.all().forEach { session.photo(inspection, cozinha.id, it) }
        snapshot = session.journey.snapshot(inspection)!!
        assertEquals(JourneyStep.REVIEW, snapshot.step)
        assertNull(snapshot.nextRoomId)
        assertNull(snapshot.nextCategory)
        session.close()
    }

    @Test
    fun roomProgressSeparatesPhotosFindingsAndCoverage() = runTest {
        val session = journeySession()
        val repo = session.repository
        val inspection = session.draft()
        val room = repo.addRoom(inspection, "Sala")
        val empty = repo.addRoom(inspection, "Varanda")
        val problem = session.photo(inspection, room.id, null)
        repo.addFinding(room.id, problem.id, FindingPreset.CRACK, null)
        repo.addFinding(room.id, problem.id, FindingPreset.STAIN, null)
        assertEquals(problem.id, session.journey.snapshot(inspection)!!.rooms[0].preview?.id)

        val overview = session.photo(inspection, room.id, ShotCategory.OVERVIEW)
        session.photo(inspection, room.id, ShotCategory.OVERVIEW)
        session.photo(inspection, room.id, ShotCategory.CEILING)
        repo.setRoomNotApplicable(room.id, setOf(ShotCategory.CEILING))
        session.photo(inspection, null, ShotCategory.FLOOR)

        val snapshot = session.journey.snapshot(inspection)!!
        val sala = snapshot.rooms.first { it.room.id == room.id }
        assertEquals(4, sala.photoCount)
        assertEquals(2, sala.findingCount)
        assertEquals(mapOf(ShotCategory.OVERVIEW to 2), sala.covered)
        assertEquals(setOf(ShotCategory.CEILING), sala.notApplicable)
        assertEquals(listOf(ShotCategory.WALLS, ShotCategory.OPENINGS, ShotCategory.FLOOR), sala.missing)
        assertEquals(overview.id, sala.preview?.id)
        assertNull(snapshot.rooms.first { it.room.id == empty.id }.preview)
        // The photo without a Room is counted and covers nothing.
        assertEquals(5, snapshot.photoCount)
        assertEquals(2, snapshot.findingCount)
        session.close()
    }

    @Test
    fun snapshotAgreesWithSealCoverageAndCard() = runTest {
        val session = journeySession()
        val repo = session.repository
        val inspection = session.draft()
        val sala = repo.addRoom(inspection, "Sala")
        val lavabo = repo.addRoom(inspection, "Lavabo")
        repo.setRoomNotApplicable(lavabo.id, setOf(ShotCategory.OPENINGS))
        ShotCategory.all().forEach { session.photo(inspection, sala.id, it) }
        session.photo(inspection, lavabo.id, ShotCategory.FLOOR)
        session.photo(inspection, lavabo.id, ShotCategory.OPENINGS)

        val snapshot = session.journey.snapshot(inspection)!!
        for (progress in snapshot.rooms) {
            val sealing = session.coverage.roomCoverage(progress.room.id)
            assertEquals(sealing.captured, progress.covered.keys.map { it.name }.toSet())
            assertEquals(session.coverage.missingCategories(progress.room.id), progress.missing)
        }
        val card = session.cards.card(inspection)!!
        assertEquals(snapshot.step, card.step)
        assertEquals(snapshot.propertyId to snapshot.propertyLabel, card.propertyId to card.propertyLabel)
        assertEquals(snapshot.rooms.sumOf { it.covered.size }, card.coveredShots)
        assertEquals(9, card.requiredShots)
        session.close()
    }

    @Test
    fun sealedOffersNoNextShotAndMissingInspectionIsNull() = runTest {
        val session = journeySession()
        val inspection = session.draft()
        session.repository.addRoom(inspection, "Sala")
        session.db.inspectionDao().update(
            session.repository.getInspection(inspection)!!.copy(status = STATUS_SEALED),
        )
        val snapshot = session.journey.snapshot(inspection)!!
        assertEquals(JourneyStep.REPORT, snapshot.step)
        assertEquals(5, snapshot.rooms.single().missing.size)
        assertNull(snapshot.nextRoomId)
        assertNull(session.journey.snapshot("ghost"))
        session.close()
    }

    @Test
    fun equalSortFallsBackToTheReportOrder() = runTest {
        val session = journeySession()
        val inspection = session.draft()
        val ids = (1..6).map { session.repository.addRoom(inspection, "Quarto $it", sortHint = 0).id }
        assertEquals(ids.sorted(), session.journey.snapshot(inspection)!!.rooms.map { it.room.id })
        session.close()
    }

    @Test
    fun nextShotFinishesGivenRoomThenMovesOnThenWraps() {
        val floor = ShotCategory.FLOOR
        val walls = ShotCategory.WALLS
        val rooms = listOf(progress("a", floor), progress("b", walls, floor), progress("c"), progress("d", walls))
        assertEquals(NextShot("a", floor), nextShot(rooms))
        assertEquals(NextShot("b", walls), nextShot(rooms, "b"))
        assertEquals(NextShot("d", walls), nextShot(rooms, "c"))
        // A deleted Room behaves like no Room at all.
        assertEquals(NextShot("a", floor), nextShot(rooms, "ghost"))

        val lastDone = listOf(progress("a", floor), progress("b"), progress("c"))
        assertEquals(NextShot("a", floor), nextShot(lastDone, "c"))
        assertNull(nextShot(listOf(progress("a"), progress("b")), "b"))
        assertNull(nextShot(emptyList(), "a"))
    }
}
