package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class InspectionKindChangeTest {
    private suspend fun LocalSession.start(kind: String): String =
        starter.start(JourneyStartRequest(PropertyChoice.New(startAddress), kind, listOf("Sala", "Cozinha"))).inspectionId

    private suspend fun LocalSession.photo(inspectionId: String, id: String) {
        val stored = originals.storeOriginal(id, pdfTestPhoto())
        repository.recordEvidence(inspectionId, repository.roomsFor(inspectionId).first().id, "$id.bin", "image/jpeg",
            stored.size, stored.sha256, evidenceId = id)
    }

    @Test
    fun entryAndTechnicalSwapWithoutLosingWork() = runTest {
        withStartSession { session ->
            val reports = ReportDetailsRepository(session.db)
            val id = session.start("entry")
            session.photo(id, "kind-photo")
            val rooms = session.repository.roomsFor(id)
            val entry = assertNotNull(session.repository.getInspection(id))
            reports.save(id, reports.get(id).copy(participants = "Maria", authorAcknowledged = true))

            val technical = session.kindChange.changeKind(id, "technical")
            assertEquals(technical, session.repository.getInspection(id))
            assertEquals(entry.copy(kind = "technical", tenancyId = null), technical)
            assertNull(session.db.tenancyDao().get(assertNotNull(entry.tenancyId)))
            assertEquals(rooms, session.repository.roomsFor(id))
            assertEquals(listOf("kind-photo"), session.repository.evidencesFor(id).map { it.id })
            val details = reports.get(id)
            assertEquals("technical" to "Maria", details.profile to details.participants)
            // Saving needs profile and kind to agree.
            reports.save(id, details.copy(scope = "Sala", authorAcknowledged = true,
                professionalReview = ProfessionalReview(true, true, true, "Consulta", "2026-12-01")))

            val back = session.kindChange.changeKind(id, "entry")
            assertEquals(entry.propertyId, session.db.tenancyDao().get(assertNotNull(back.tenancyId))?.propertyId)
            val rental = reports.get(id)
            assertEquals(listOf("rental", "Sala"), listOf(rental.profile, rental.scope))
            // Declarations made for the other document are not carried over.
            assertEquals(false, rental.authorAcknowledged)
            assertEquals(ProfessionalReview(consultationSource = "Consulta", consultationDate = "2026-12-01"), rental.professionalReview)
            reports.save(id, rental)
        }
    }

    @Test
    fun technicalBecomesAnEntryThatCanBeSealed() = runTest {
        withStartSession { session ->
            val property = session.repository.createProperty("Rua Direta, 1")
            val id = session.repository.createTechnicalInspection(property.id).id
            session.kindChange.changeKind(id, "entry")
            session.repository.addRoom(id, "Sala")
            session.photo(id, "kind-sealed")
            val sealed = LocalSealer(session.db, session.originals, platformSigner(session.filesDir)).seal(id)
            assertEquals("entry", manifestSnapshot((sealed as SealOutcome.Sealed).manifest).inspection.kind)
            assertFailsWith<SealedModificationException> { session.kindChange.changeKind(id, "technical") }
            assertEquals("entry", session.repository.getInspection(id)?.kind)
        }
    }

    @Test
    fun exitsAndEntriesWithAnExitKeepTheirKind() = runTest {
        withStartSession { session ->
            val entry = session.sealedEntry("Sala")
            val tenancyId = assertNotNull(entry.tenancyId)
            val exit = session.starter.openOrStartExit(tenancyId)
            val draftEntry = session.repository.createInspection(tenancyId)
            val before = session.startRows()
            assertFailsWith<LocalValidationException> { session.kindChange.changeKind(exit.id, "technical") }
            assertFailsWith<LocalValidationException> { session.kindChange.changeKind(draftEntry.id, "technical") }
            assertFailsWith<LocalValidationException> { session.kindChange.changeKind(session.start("technical"), "exit") }
            assertFailsWith<LocalValidationException> { session.kindChange.changeKind("ghost", "technical") }
            assertEquals(tenancyId, session.repository.getInspection(draftEntry.id)?.tenancyId)
            assertEquals(before.getValue("tenancies"), session.startRows().getValue("tenancies"))
        }
    }

    @Test
    fun aTenancyStillInUseSurvivesAndTheSameKindIsANoOp() = runTest {
        withStartSession { session ->
            val id = session.start("entry")
            val tenancyId = assertNotNull(session.repository.getInspection(id)?.tenancyId)
            val other = session.repository.createInspection(tenancyId)
            session.kindChange.changeKind(id, "technical")
            assertEquals(listOf(other.id), session.repository.inspectionsForTenancy(tenancyId).map { it.id })
            val before = session.startRows()
            session.kindChange.changeKind(other.id, "entry")
            assertEquals(tenancyId, session.repository.getInspection(other.id)?.tenancyId)
            assertEquals(before, session.startRows())
        }
    }

    @Test
    fun aRefusedWriteUndoesTheWholeChange() = runTest {
        withStartSession { session ->
            val id = session.start("entry")
            val reports = ReportDetailsRepository(session.db)
            reports.save(id, reports.get(id).copy(participants = "Maria"))
            val entry = session.repository.getInspection(id)
            session.whileFailing("UPDATE ON inspection_report_details") {
                assertFails { session.kindChange.changeKind(id, "technical") }
            }
            assertEquals(entry, session.repository.getInspection(id))
            assertNotNull(session.db.tenancyDao().get(assertNotNull(entry?.tenancyId)))
            assertEquals("rental", reports.get(id).profile)
        }
    }

    // Author defaults a rental never receives must not reach it through a
    // corrected answer: the full CPF would travel in the exported ZIP.
    @Test
    fun authorDefaultsOfATechnicalInspectionStayOutOfTheRental() = runTest {
        withStartSession { session ->
            val profile = AuthorProfile(name = "Ana", title = "Arquiteta", company = "Estúdio", council = "CAU", councilState = "MT",
                registration = "A1", email = "ana@example.com", phone = "65 99999-0000", cpf = "529.982.247-25", rememberCpf = true,
                methods = "Visual", limitations = "Sem ensaios", references = "Lei", standards = "NBR")
            session.profiles.save(profile)
            val reports = ReportDetailsRepository(session.db)
            val id = session.start(KIND_TECHNICAL)
            assertEquals("529.982.247-25", reports.get(id).identification?.cpf)
            reports.save(id, reports.get(id).copy(participants = "Maria", limitations = "Telhado sem acesso"))

            session.kindChange.changeKind(id, KIND_ENTRY)
            // Exactly what a rental starts with, plus what was typed.
            assertEquals(
                reports.get(session.start(KIND_ENTRY)).copy(participants = "Maria", limitations = "Telhado sem acesso"),
                reports.get(id),
            )

            session.profiles.save(profile.copy(useInRental = true))
            val opted = session.start(KIND_TECHNICAL)
            session.kindChange.changeKind(opted, KIND_ENTRY)
            assertEquals(reports.get(session.start(KIND_ENTRY)), reports.get(opted))
        }
    }
}
