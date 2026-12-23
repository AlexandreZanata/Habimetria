package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RoomAdditionTest {
    private suspend fun LocalSession.draft(vararg rooms: String): String =
        starter.start(JourneyStartRequest(PropertyChoice.New(startAddress), "entry", rooms.toList())).inspectionId

    private suspend fun LocalSession.order(inspectionId: String) = repository.roomsFor(inspectionId).map { it.label to it.sort }

    @Test
    fun roomsAddedAfterADeletionGoLastWithoutSharingAPosition() = runTest {
        withStartSession { session ->
            val id = session.draft("Sala", "Cozinha", "Quarto")
            session.repository.deleteRoom(session.repository.roomsFor(id).first().id)
            session.repository.addRoom(id, "Varanda")
            session.repository.addRooms(id, listOf("Garagem", "Banheiro"))
            session.roomPresets.add("Porão")
            session.repository.addRoomsFromPresets(id)
            assertEquals(listOf("Cozinha" to 1, "Quarto" to 2, "Varanda" to 3, "Garagem" to 4, "Banheiro" to 5, "Porão" to 6),
                session.order(id))
        }
    }

    @Test
    fun existingNamesAreSkippedAndOnlyNewRoomsReturned() = runTest {
        withStartSession { session ->
            val id = session.draft("Sala")
            val added = session.repository.addRooms(id, listOf(" sala", "Cozinha ", "COZINHA"))
            assertEquals(listOf("Cozinha"), added.map { it.label })
            assertTrue(session.repository.addRooms(id, listOf("Cozinha")).isEmpty())
            assertEquals(listOf("Sala" to 0, "Cozinha" to 1), session.order(id))
        }
    }

    @Test
    fun oneBadNameOrFailedRowAddsNothing() = runTest {
        withStartSession { session ->
            val id = session.draft("Sala")
            assertFailsWith<LocalValidationException> { session.repository.addRooms(id, listOf("Cozinha", " ")) }
            session.roomPresets.add("Quarto")
            session.roomPresets.add("Varanda")
            session.whileFailing("INSERT ON rooms", "NEW.label = 'Varanda'") {
                assertFails { session.repository.addRooms(id, listOf("Cozinha", "Varanda")) }
                assertFails { session.repository.addRoomsFromPresets(id) }
            }
            assertEquals(listOf("Sala" to 0), session.order(id))
        }
    }

    @Test
    fun sealedInspectionRefusesNewRooms() = runTest {
        withStartSession { session ->
            val id = session.draft("Sala")
            session.markSealed(id)
            assertFailsWith<SealedModificationException> { session.repository.addRooms(id, listOf("Cozinha")) }
            assertEquals(listOf("Sala" to 0), session.order(id))
        }
    }
}
