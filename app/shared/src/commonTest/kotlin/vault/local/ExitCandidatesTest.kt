package vault.local

import kotlinx.coroutines.test.runTest
import vault.local.db.LocalInspection
import vault.local.db.LocalTenancy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExitCandidatesTest {
    private suspend fun LocalSession.start(kind: String, property: PropertyChoice): LocalInspection =
        assertNotNull(repository.getInspection(starter.start(JourneyStartRequest(property, kind, listOf("Sala"))).inspectionId))

    @Test
    fun onlySealedEntriesWithoutExitOnActivePropertiesAreListed() = runTest {
        withStartSession { session ->
            val ready = session.start("entry", PropertyChoice.New(startAddress, "Casa"))
            session.markSealed(ready.id, "2026-12-01T10:00:00Z")
            session.start("entry", PropertyChoice.New(startAddress.copy(number = "2")))
            val technical = session.start("technical", PropertyChoice.New(startAddress.copy(number = "3")))
            session.markSealed(technical.id)
            val standalone = session.start("exit", PropertyChoice.New(startAddress.copy(number = "4")))
            session.markSealed(standalone.id)
            val archived = session.start("entry", PropertyChoice.New(startAddress.copy(number = "5")))
            session.markSealed(archived.id)
            session.propertyRemoval.archive(assertNotNull(archived.propertyId))

            assertEquals(listOf(ExitCandidate(assertNotNull(ready.tenancyId), assertNotNull(ready.propertyId), "Casa",
                ready.id, "2026-12-01T10:00:00Z")), session.exitCandidates.list())

            // A draft exit already takes the place.
            session.starter.openOrStartExit(assertNotNull(ready.tenancyId))
            assertTrue(session.exitCandidates.list().isEmpty())
        }
    }

    @Test
    fun eachTenancyOfOnePropertyIsItsOwnRowNewestFirst() = runTest {
        withStartSession { session ->
            val first = session.start("entry", PropertyChoice.New(startAddress))
            val propertyId = assertNotNull(first.propertyId)
            val second = session.start("entry", PropertyChoice.Existing(propertyId))
            val elsewhere = session.start("entry", PropertyChoice.New(startAddress.copy(number = "9")))
            session.markSealed(first.id, "2025-01-10T10:00:00Z")
            session.markSealed(second.id, "2026-06-10T10:00:00Z")
            session.markSealed(elsewhere.id, "2026-12-10T10:00:00Z")

            assertEquals(listOf(elsewhere.id, second.id, first.id), session.exitCandidates.list().map { it.entryInspectionId })
            assertEquals(listOf(elsewhere.id), session.exitCandidates.list(limit = 1).map { it.entryInspectionId })
            val ofProperty = session.exitCandidates.forProperty(propertyId)
            assertEquals(listOf(second.id, first.id), ofProperty.map { it.entryInspectionId })
            assertEquals("Rua das Flores, 42, Apto 101 — Centro", ofProperty.first().propertyLabel)
        }
    }

    // Older data may hold two entries in one Tenancy. The list and the exit
    // must agree on which one counts, or a listed row would lead to an error.
    @Test
    fun aTenancyWithTwoEntriesFollowsTheFirstOne() = runTest {
        withStartSession { session ->
            val first = session.start("entry", PropertyChoice.New(startAddress))
            val tenancyId = assertNotNull(first.tenancyId)
            val second = session.repository.createInspection(tenancyId)
            session.markSealed(second.id)
            assertTrue(session.exitCandidates.list().isEmpty())

            session.markSealed(first.id)
            assertEquals(listOf(first.id), session.exitCandidates.list().map { it.entryInspectionId })
            val exit = session.starter.openOrStartExit(tenancyId)
            assertEquals(session.repository.roomsFor(first.id).map { it.id }, session.repository.roomsFor(exit.id).map { it.sourceRoomId })
        }
    }

    // Exits usually follow the oldest entries, which come last in the list.
    @Test
    fun theOldestOpenEntryIsNeverLeftOut() = runTest {
        withStartSession { session ->
            val oldest = session.start(KIND_ENTRY, PropertyChoice.New(startAddress))
            session.markSealed(oldest.id, "2020-01-10T10:00:00Z")
            repeat(210) {
                val tenancy = LocalTenancy("ten$it", assertNotNull(oldest.propertyId), KIND_ENTRY, oldest.createdAtDevice)
                session.db.tenancyDao().insert(tenancy)
                session.db.inspectionDao().insert(oldest.copy(id = "i$it", tenancyId = tenancy.id,
                    status = STATUS_SEALED, sealedAtDevice = "2026-01-10T10:00:00Z"))
            }
            assertEquals(oldest.id, session.exitCandidates.list().last().entryInspectionId)
            assertEquals(211, session.exitCandidates.list().size)
        }
    }
}
