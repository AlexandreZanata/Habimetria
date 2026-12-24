package vault.local

import kotlinx.coroutines.test.runTest
import vault.local.db.LocalInspection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompareSummaryTest {

    // Entry with two Rooms, one category not applicable, then its exit.
    private suspend fun FindingsFixture.linkedExit(): LocalInspection {
        val entry = entry(property())
        val sala = repo.addRoom(entry.id, "Sala")
        val quintal = repo.addRoom(entry.id, "Quintal")
        repo.setRoomNotApplicable(quintal.id, setOf(ShotCategory.CEILING))
        photo(entry.id, sala.id, ShotCategory.WALLS)
        photo(entry.id, quintal.id, ShotCategory.FLOOR)
        seal(entry.id)
        return repo.startExitInspection(entry.tenancyId!!)
    }

    private suspend fun FindingsFixture.tag(exit: LocalInspection, pair: PositionPair, tag: CompareTag) {
        session.compare.setTag(exit.tenancyId!!, pair.entryRoomId, pair.exitRoomId, pair.category, tag)
    }

    @Test
    fun pairsKeepRoomsApartAndSkipUnlinkedOnes() = runTest {
        withFindings {
            val exit = linkedExit()
            val (sala, quintal) = repo.roomsFor(exit.id)
            repo.addRoom(exit.id, "Depósito")
            val floor = photo(exit.id, quintal.id, ShotCategory.FLOOR)
            photo(exit.id, quintal.id)

            val pairs = session.compare.pairsForExit(exit.id)
            assertEquals(List(5) { "Sala" } + List(4) { "Quintal" }, pairs.map { it.roomLabel })
            val withEntry = pairs.filter { it.entryEvidence != null }
            assertEquals(
                listOf(sala.id to ShotCategory.WALLS, quintal.id to ShotCategory.FLOOR),
                withEntry.map { it.exitRoomId to it.category },
            )
            assertEquals(listOf(floor.id), pairs.mapNotNull { it.exitEvidence?.id })
        }
    }

    @Test
    fun summaryCountsTagsOfTheVisiblePairs() = runTest {
        withFindings {
            val exit = linkedExit()
            assertEquals(CompareSummary(9, 0, 0, 0), session.compare.summaryForExit(exit.id))

            val pairs = session.compare.pairsForExit(exit.id)
            tag(exit, pairs[0], CompareTag.NO_CHANGE)
            tag(exit, pairs[1], CompareTag.CHANGED)
            tag(exit, pairs[2], CompareTag.WEAR)
            tag(exit, pairs[5], CompareTag.CHANGED)
            assertEquals(CompareSummary(9, 4, 2, 1), session.compare.summaryForExit(exit.id))

            // The tagged category stops applying: pair and tag both leave.
            repo.setRoomNotApplicable(pairs[1].exitRoomId, setOf(pairs[1].category))
            assertEquals(CompareSummary(8, 3, 1, 1), session.compare.summaryForExit(exit.id))
        }
    }

    @Test
    fun tagsCanBeClearedBeforeAndAfterTheSeal() = runTest {
        withFindings {
            val exit = linkedExit()
            val (first, second) = session.compare.pairsForExit(exit.id)
            tag(exit, first, CompareTag.CHANGED)
            tag(exit, second, CompareTag.WEAR)

            session.compare.clearTag(first.exitRoomId, first.category)
            session.compare.clearTag(first.exitRoomId, first.category)
            assertEquals(listOf(null, CompareTag.WEAR), session.compare.pairsForExit(exit.id).take(2).map { it.tag })

            photo(exit.id, first.exitRoomId, ShotCategory.OVERVIEW)
            val manifest = seal(exit.id)
            tag(exit, first, CompareTag.NO_CHANGE)
            session.compare.clearTag(second.exitRoomId, second.category)
            assertEquals(CompareSummary(9, 1, 0, 0), session.compare.summaryForExit(exit.id))
            assertEquals(manifest, session.db.manifestDao().getByInspection(exit.id))
        }
    }

    @Test
    fun standaloneExitHasNothingToCompare() = runTest {
        withFindings {
            val linked = linkedExit()
            assertTrue(session.compare.hasLinkedEntry(linked.id))
            val entryId = repo.entryInspectionFor(linked.tenancyId!!)!!.id
            assertFalse(session.compare.hasLinkedEntry(entryId))

            val standalone = repo.createInspection(repo.createTenancy(property()).id, kind = "exit")
            repo.addRoom(standalone.id, "Sala")
            assertFalse(session.compare.hasLinkedEntry(standalone.id))
            assertEquals(CompareSummary(0, 0, 0, 0), session.compare.summaryForExit(standalone.id))
            assertFailsWith<LocalValidationException> { session.compare.pairsForExit(standalone.id) }
            assertFalse(session.compare.hasLinkedEntry("ins_missing"))
        }
    }
}
