package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JourneyStartTest {
    private fun request(vararg rooms: String, kind: String = "entry", property: PropertyChoice = PropertyChoice.New(startAddress, " Casa ")) =
        JourneyStartRequest(property, kind, rooms.toList())

    @Test
    fun lastAnswerCreatesTheWholeDraft() = runTest {
        withStartSession { session ->
            val started = session.starter.start(request("Sala", " Cozinha ").copy(city = " Cuiabá ", state = "MT"))

            val property = assertNotNull(session.repository.getProperty(started.propertyId))
            assertEquals("Rua das Flores, 42, Apto 101 — Centro", property.address)
            assertEquals("Casa", property.nickname)
            val inspection = assertNotNull(session.repository.getInspection(started.inspectionId))
            assertEquals(listOf("entry", STATUS_DRAFT, property.id), listOf(inspection.kind, inspection.status, inspection.propertyId))
            assertEquals(property.id, session.db.tenancyDao().get(assertNotNull(inspection.tenancyId))?.propertyId)
            val rooms = session.repository.roomsFor(inspection.id)
            assertEquals(listOf("Sala" to 0, "Cozinha" to 1), rooms.map { it.label to it.sort })
            assertEquals(2, rooms.map { it.roomKey }.distinct().size)
            val details = ReportDetailsRepository(session.db).get(inspection.id)
            assertEquals("Cuiabá" to "MT", details.propertyMunicipality to details.propertyState)
            // Same day the screens show for this Inspection.
            assertEquals(deviceLocalDate(inspection.createdAtDevice), details.context.inspectionDate)
            assertTrue(validReportDate(details.context.inspectionDate))
        }
    }

    @Test
    fun aRefusedRowLeavesNothingAndARetryWorks() = runTest {
        withStartSession { session ->
            val before = session.startRows()
            val request = request("Sala", "Cozinha").copy(city = "Cuiabá", state = "MT")
            session.whileFailing("INSERT ON rooms", "NEW.label = 'Cozinha'") {
                assertFails { session.starter.start(request) }
                assertEquals(before, session.startRows())
            }
            // The last write of the transaction undoes every earlier one.
            session.whileFailing("INSERT ON inspection_report_details") {
                assertFails { session.starter.start(request) }
                assertEquals(before, session.startRows())
            }
            session.starter.start(request)
            assertEquals(listOf(1L, 1L, 1L, 2L, 1L), session.startRows().values.toList())
        }
    }

    @Test
    fun existingPropertyIsReusedUnlessArchived() = runTest {
        withStartSession { session ->
            val first = session.starter.start(request("Sala"))
            val again = session.starter.start(request("Sala", property = PropertyChoice.Existing(first.propertyId)))
            assertEquals(first.propertyId, again.propertyId)
            assertNotEquals(first.inspectionId, again.inspectionId)
            assertEquals(1, session.repository.listProperties().size)
            assertEquals(2, session.db.tenancyDao().listForProperty(first.propertyId).size)

            session.propertyRemoval.archive(first.propertyId)
            val before = session.startRows()
            for (kind in listOf("entry", "exit", "technical")) {
                assertFailsWith<LocalValidationException> {
                    session.starter.start(request(kind = kind, property = PropertyChoice.Existing(first.propertyId)))
                }
            }
            val tenancyId = assertNotNull(session.repository.getInspection(first.inspectionId)?.tenancyId)
            assertFailsWith<LocalValidationException> { session.repository.createInspection(tenancyId) }
            assertEquals(before, session.startRows())
        }
    }

    @Test
    fun invalidAnswersWriteNothing() = runTest {
        withStartSession { session ->
            val invalid = listOf(
                request("Sala", "   "), request("x".repeat(MAX_ROOM_LABEL + 1)), request("Sala", kind = "visit"),
                request("Sala", property = PropertyChoice.Existing("ghost")),
                request("Sala", property = PropertyChoice.New(startAddress.copy(number = " "))),
                request("Sala", property = PropertyChoice.New(startAddress.copy(street = "R"))),
                request("Sala", property = PropertyChoice.New(startAddress.copy(neighborhood = ""))),
            )
            for (request in invalid) assertFailsWith<LocalValidationException> { session.starter.start(request) }
            assertEquals(setOf(0L), session.startRows().values.toSet())
        }
    }

    @Test
    fun roomsMayWaitAndRepeatedNamesAreOneRoom() = runTest {
        withStartSession { session ->
            val empty = session.starter.start(request())
            assertTrue(session.repository.roomsFor(empty.inspectionId).isEmpty())
            val repeated = session.starter.start(request("Sala", "Quarto", "sala ", "QUARTO", "Varanda"))
            assertEquals(listOf("Sala" to 0, "Quarto" to 1, "Varanda" to 2),
                session.repository.roomsFor(repeated.inspectionId).map { it.label to it.sort })
        }
    }

    @Test
    fun technicalHasNoTenancyAndStandaloneExitHasNoEntryLink() = runTest {
        withStartSession { session ->
            val technical = session.starter.start(request("Sala", kind = "technical"))
            assertNull(session.repository.getInspection(technical.inspectionId)?.tenancyId)
            assertEquals("technical", ReportDetailsRepository(session.db).get(technical.inspectionId).profile)

            val exit = session.starter.start(request("Sala", kind = "exit"))
            val tenancyId = assertNotNull(session.repository.getInspection(exit.inspectionId)?.tenancyId)
            assertNull(session.repository.entryInspectionFor(tenancyId))
            assertNull(session.repository.roomsFor(exit.inspectionId).single().sourceRoomId)
        }
    }

    @Test
    fun laterInspectionReusesOnlyTheCityOfItsProperty() = runTest {
        withStartSession { session ->
            val reports = ReportDetailsRepository(session.db)
            val first = session.starter.start(request().copy(city = "Cuiabá", state = "MT"))
            reports.save(first.inspectionId, reports.get(first.inspectionId).copy(participants = "Maria", purpose = "Outra"))

            val same = PropertyChoice.Existing(first.propertyId)
            val second = reports.get(session.starter.start(request(property = same)).inspectionId)
            assertEquals("Cuiabá" to "MT", second.propertyMunicipality to second.propertyState)
            assertEquals("" to "", second.participants to second.purpose)

            val typed = reports.get(session.starter.start(request(property = same).copy(city = "Sinop")).inspectionId)
            assertEquals("Sinop" to "", typed.propertyMunicipality to typed.propertyState)

            val other = reports.get(session.starter.start(request(property = PropertyChoice.New(startAddress.copy(number = "7")))).inspectionId)
            assertEquals("", other.propertyMunicipality)
        }
    }

    @Test
    fun authorDefaultsEnterOnlyTheNewDraft() = runTest {
        withStartSession { session ->
            val before = session.starter.start(request(kind = "technical"))
            session.profiles.save(AuthorProfile(name = "Ana", council = "CAU", councilState = "MT", registration = "A1"))
            val after = session.starter.start(request(kind = "technical"))
            val rental = session.starter.start(request())
            val reports = ReportDetailsRepository(session.db)
            assertEquals(listOf("", "Ana", ""),
                listOf(before, after, rental).map { reports.get(it.inspectionId).authorName })
            assertEquals("A1", reports.get(after.inspectionId).registration)
        }
    }

    @Test
    fun anAddressTypedAgainFindsTheActiveProperty() = runTest {
        withStartSession { session ->
            val first = session.starter.start(request())
            val typed = AddressParts(" rua  das FLÔRES", "42", "apto. 101", "Outro bairro")
            assertEquals(first.propertyId, session.starter.matchingProperty(typed)?.id)
            assertNull(session.starter.matchingProperty(typed.copy(complement = "102")))
            session.propertyRemoval.archive(first.propertyId)
            assertNull(session.starter.matchingProperty(typed))
        }
    }
}
