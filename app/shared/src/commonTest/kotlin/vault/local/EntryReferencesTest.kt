package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EntryReferencesTest {

    @Test
    fun latestEntryPhotoPerCategoryIsTheReference() = runTest {
        withFindings {
            val entry = entry(property())
            val room = repo.addRoom(entry.id, "Sala")
            photo(entry.id, room.id, ShotCategory.OVERVIEW)
            val latest = photo(entry.id, room.id, ShotCategory.OVERVIEW)
            val floor = photo(entry.id, room.id, ShotCategory.FLOOR)
            // A problem photo has no category and is nobody's reference.
            photo(entry.id, room.id)
            seal(entry.id)
            val exit = repo.startExitInspection(entry.tenancyId!!)
            val exitRoom = repo.roomsFor(exit.id).single()
            photo(exit.id, exitRoom.id, ShotCategory.WALLS)

            assertEquals(
                mapOf(ShotCategory.OVERVIEW to latest, ShotCategory.FLOOR to floor),
                session.entryReferences.entryReferencesFor(exitRoom.id),
            )
        }
    }

    @Test
    fun roomsWithoutAnEntryLinkHaveNoReference() = runTest {
        withFindings {
            val entry = entry(property())
            val room = repo.addRoom(entry.id, "Sala")
            photo(entry.id, room.id, ShotCategory.OVERVIEW)
            seal(entry.id)
            val exit = repo.startExitInspection(entry.tenancyId!!)
            val added = repo.addRoom(exit.id, "Depósito")

            assertTrue(session.entryReferences.entryReferencesFor(added.id).isEmpty())
            assertTrue(session.entryReferences.entryReferencesFor(room.id).isEmpty())
            assertTrue(session.entryReferences.entryReferencesFor("room_missing").isEmpty())
        }
    }
}
