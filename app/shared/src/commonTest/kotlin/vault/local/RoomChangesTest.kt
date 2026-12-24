package vault.local

import kotlinx.coroutines.test.runTest
import vault.local.db.InspectionDeleteOutcome
import vault.local.db.PropertyDeleteOutcome
import vault.local.db.VisualDiff
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoomChangesTest {
    // A tag names its Room by id without a foreign key. Left behind, it
    // would keep the entry and the Property undeletable forever.
    @Test
    fun aRemovedExitRoomTakesItsTagsAlong() = runTest {
        withStartSession { session ->
            val entry = session.sealedEntry("Sala", "Cozinha")
            val tenancyId = assertNotNull(entry.tenancyId)
            val exit = session.starter.openOrStartExit(tenancyId)
            val (sala, cozinha) = session.repository.roomsFor(exit.id)
            for (room in listOf(sala, cozinha)) {
                session.compare.setTag(tenancyId, assertNotNull(room.sourceRoomId), room.id, ShotCategory.WALLS, CompareTag.CHANGED)
            }
            session.db.visualDiffDao().insert(VisualDiff("diff", tenancyId, exit.id, assertNotNull(sala.sourceRoomId), sala.id,
                "WALLS", "", "", "", DiffStatus.PENDING.serial, deviceNowIso()))

            session.whileFailing("DELETE ON rooms") { assertFails { session.repository.deleteRoom(sala.id) } }
            assertEquals(2, session.compare.tagsForTenancy(tenancyId).size)

            session.repository.deleteRoom(sala.id)
            assertEquals(listOf(cozinha.id), session.compare.tagsForTenancy(tenancyId).map { it.exitRoomId })
            assertTrue(session.diff.listForExit(exit.id).isEmpty())

            assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(exit.id))
            assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(entry.id))
            assertIs<PropertyDeleteOutcome.Deleted>(session.propertyRemoval.deleteEmpty(assertNotNull(entry.propertyId)))
        }
    }

    // The comparison may still be on screen while its exit is removed.
    @Test
    fun aTagIsRefusedOnceItsRoomIsGone() = runTest {
        withStartSession { session ->
            val entry = session.sealedEntry("Sala")
            val tenancyId = assertNotNull(entry.tenancyId)
            val exit = session.starter.openOrStartExit(tenancyId)
            val pair = session.compare.pairsForExit(exit.id).first()
            assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(exit.id))

            assertFailsWith<LocalValidationException> {
                session.compare.setTag(tenancyId, pair.entryRoomId, pair.exitRoomId, pair.category, CompareTag.WEAR)
            }
            assertTrue(session.compare.tagsForTenancy(tenancyId).isEmpty())
            assertIs<InspectionDeleteOutcome.Deleted>(session.inspectionRemoval.delete(entry.id))
        }
    }

    @Test
    fun aFailedMoveKeepsTheWholeOldOrder() = runTest {
        withStartSession { session ->
            val started = session.starter.start(
                JourneyStartRequest(PropertyChoice.New(startAddress), KIND_ENTRY, listOf("Sala", "Cozinha", "Quarto")))
            val before = session.repository.roomsFor(started.inspectionId)
            session.whileFailing("UPDATE ON rooms", "NEW.label = 'Cozinha'") {
                assertFails { session.repository.moveRoom(before.last().id, 0) }
            }
            assertEquals(before, session.repository.roomsFor(started.inspectionId))
            assertEquals(listOf("Quarto" to 0, "Sala" to 1, "Cozinha" to 2),
                session.repository.moveRoom(before.last().id, 0).map { it.label to it.sort })
        }
    }
}
