package vault.local

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LinkedExitStartTest {
    @Test
    fun exitCopiesRoomsAndTheDataOfTheSameRental() = runTest {
        withStartSession { session ->
            val reports = ReportDetailsRepository(session.db)
            val started = session.starter.start(
                JourneyStartRequest(PropertyChoice.New(startAddress), "entry", listOf("Sala", "Cozinha"), "Cuiabá", "MT"))
            val sala = session.repository.roomsFor(started.inspectionId).first()
            session.repository.setRoomNotApplicable(sala.id, setOf(ShotCategory.CEILING))
            reports.save(started.inspectionId, reports.get(started.inspectionId).copy(
                participants = "Maria e João", conclusions = "Da entrada", responsibilityReference = "123",
                context = ReportContext(contractReference = "C-9", organization = "Imobiliária", summary = "Da entrada")))
            session.markSealed(started.inspectionId)
            val tenancyId = assertNotNull(session.repository.getInspection(started.inspectionId)?.tenancyId)

            val exit = session.starter.openOrStartExit(tenancyId)
            assertEquals(listOf("exit", STATUS_DRAFT, started.propertyId), listOf(exit.kind, exit.status, exit.propertyId))
            val rooms = session.repository.roomsFor(exit.id)
            assertEquals(listOf("Sala", "Cozinha"), rooms.map { it.label })
            assertEquals(sala.id to "CEILING", rooms.first().sourceRoomId to rooms.first().naCategories)
            val details = reports.get(exit.id)
            assertEquals(listOf("Maria e João", "C-9", "Imobiliária", "Cuiabá", "MT"), listOf(details.participants,
                details.context.contractReference, details.context.organization, details.propertyMunicipality, details.propertyState))
            assertEquals(listOf("", "", ""), listOf(details.conclusions, details.responsibilityReference, details.context.summary))
        }
    }

    @Test
    fun repeatedAndSimultaneousTapsOpenOneDraft() = runTest {
        withStartSession { session ->
            val tenancyId = assertNotNull(session.sealedEntry("Sala").tenancyId)
            val opened = listOf(async { session.starter.openOrStartExit(tenancyId) },
                async { session.starter.openOrStartExit(tenancyId) }).awaitAll()
            assertEquals(1, opened.map { it.id }.distinct().size)
            // Work already done in the draft is never replaced by a new copy.
            session.repository.addRoom(opened.first().id, "Varanda")
            assertEquals(opened.first().id, session.starter.openOrStartExit(tenancyId).id)
            assertEquals(listOf("Sala", "Varanda"), session.repository.roomsFor(opened.first().id).map { it.label })
            // The strict path keeps refusing a second exit.
            assertFailsWith<LocalValidationException> { session.repository.startExitInspection(tenancyId) }
        }
    }

    @Test
    fun aSealedExitIsNeverReopenedNorDuplicated() = runTest {
        withStartSession { session ->
            val tenancyId = assertNotNull(session.sealedEntry("Sala").tenancyId)
            session.markSealed(session.starter.openOrStartExit(tenancyId).id)
            val before = session.startRows()
            assertFailsWith<LocalValidationException> { session.starter.openOrStartExit(tenancyId) }
            assertEquals(before, session.startRows())
        }
    }

    @Test
    fun aRefusedRoomLeavesNoExitBehind() = runTest {
        withStartSession { session ->
            val tenancyId = assertNotNull(session.sealedEntry("Sala", "Cozinha").tenancyId)
            val before = session.startRows()
            session.whileFailing("INSERT ON rooms", "NEW.label = 'Cozinha'") {
                assertFails { session.starter.openOrStartExit(tenancyId) }
                assertFails { session.repository.startExitInspection(tenancyId) }
            }
            assertEquals(before, session.startRows())
            assertNull(session.repository.exitInspectionFor(tenancyId))
            val exit = session.repository.startExitInspection(tenancyId)
            assertEquals(2, session.repository.roomsFor(exit.id).size)
            assertNotNull(exit.propertyId)
        }
    }

    @Test
    fun archivedPropertyRefusesANewExitButOpensAnExistingDraft() = runTest {
        withStartSession { session ->
            val entry = session.sealedEntry("Sala")
            val tenancyId = assertNotNull(entry.tenancyId)
            val propertyId = assertNotNull(entry.propertyId)
            session.propertyRemoval.archive(propertyId)
            assertFailsWith<LocalValidationException> { session.starter.openOrStartExit(tenancyId) }
            assertFailsWith<LocalValidationException> { session.repository.startExitInspection(tenancyId) }
            assertNull(session.repository.exitInspectionFor(tenancyId))

            session.propertyRemoval.restore(propertyId)
            val exit = session.starter.openOrStartExit(tenancyId)
            session.propertyRemoval.archive(propertyId)
            assertEquals(exit.id, session.starter.openOrStartExit(tenancyId).id)
        }
    }

    @Test
    fun exitNeedsASealedEntry() = runTest {
        withStartSession { session ->
            val draft = session.starter.start(JourneyStartRequest(PropertyChoice.New(startAddress), "entry", listOf("Sala")))
            val tenancyId = assertNotNull(session.repository.getInspection(draft.inspectionId)?.tenancyId)
            assertFailsWith<LocalValidationException> { session.starter.openOrStartExit(tenancyId) }
            assertFailsWith<LocalValidationException> { session.starter.openOrStartExit("ghost") }
            assertFalse(session.db.inspectionDao().listAll().any { it.kind == "exit" })
        }
    }
}
