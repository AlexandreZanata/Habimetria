package vault.local

import kotlin.test.*

class ReportAcknowledgementsTest {
    private val confirmed = ReportDetails(
        profile = "technical", authorName = "Ana", council = "CAU", councilState = "MT", registration = "A1",
        responsibilityType = "RRT", responsibilityReference = "1", scope = "Sala", standards = "Norma",
        propertyMunicipality = "Cuiabá", propertyState = "MT", authorAcknowledged = true,
        responsibilityDocument = ResponsibilityDocument("responsibility_1", "rrt.pdf", 10, "a".repeat(64)),
        context = ReportContext(references = "Referência"), professionalReview = ProfessionalReview(true, true, true),
    )
    private val responsibilityAck = ReportField.RESPONSIBILITY_ACK
    private val attributionsAck = ReportField.ATTRIBUTIONS_ACK
    private val standardsAck = ReportField.STANDARDS_ACK
    private val authorAck = ReportField.AUTHOR_ACK

    private fun ReportDetails.given(): Set<ReportField> = setOfNotNull(
        responsibilityAck.takeIf { professionalReview.registeredResponsibilityAcknowledged },
        attributionsAck.takeIf { professionalReview.attributionsAcknowledged },
        standardsAck.takeIf { professionalReview.standardsApplicabilityAcknowledged },
        authorAck.takeIf { authorAcknowledged },
    )

    @Test fun eachChangeClearsExactlyTheDeclarationsAboutIt() {
        val document = confirmed.responsibilityDocument!!
        listOf(
            confirmed.copy(responsibilityDocument = document.copy(id = "responsibility_2")) to setOf(responsibilityAck, authorAck),
            confirmed.copy(responsibilityDocument = null) to setOf(responsibilityAck, authorAck),
            confirmed.copy(responsibilityReference = "2") to setOf(responsibilityAck, authorAck),
            confirmed.copy(council = "CREA", responsibilityType = "ART") to setOf(responsibilityAck, attributionsAck, authorAck),
            confirmed.copy(councilState = "SP") to setOf(attributionsAck, authorAck),
            confirmed.copy(registration = "A2") to setOf(attributionsAck, authorAck),
            confirmed.copy(scope = "Cozinha") to setOf(attributionsAck, standardsAck, authorAck),
            confirmed.copy(standards = "Outra") to setOf(standardsAck, authorAck),
            confirmed.copy(context = confirmed.context.copy(references = "Outra")) to setOf(standardsAck, authorAck),
            confirmed.copy(propertyMunicipality = "Sinop") to setOf(standardsAck, authorAck),
            confirmed.copy(propertyState = "SP") to setOf(standardsAck, authorAck),
            confirmed.copy(conclusions = "Conclusão") to setOf(authorAck),
            confirmed.copy(identification = PersonalIdentification(phone = "1")) to setOf(authorAck),
        ).forEach { (after, cleared) ->
            val result = clearStaleAcknowledgements(confirmed, after)
            assertEquals(confirmed.given() - cleared, result.given(), "$after")
            assertEquals(cleared, clearedAcknowledgements(confirmed, after))
            // The same answer whether the interface asks before or after cleaning.
            assertEquals(cleared, clearedAcknowledgements(confirmed, result))
        }
    }

    @Test fun nothingIsLostWithoutAChangeOfSubject() {
        listOf(confirmed, confirmed.copy(photoLayout = "detail")).forEach { after ->
            assertEquals(after, clearStaleAcknowledgements(confirmed, after))
            assertEquals(emptySet(), clearedAcknowledgements(confirmed, after))
        }
        // Withdrawing one is the author's choice and leaves the others alone.
        val withdrawn = confirmed.copy(professionalReview = ProfessionalReview(false, true, true))
        assertEquals(withdrawn, clearStaleAcknowledgements(confirmed, withdrawn))
        assertEquals(emptySet(), clearedAcknowledgements(confirmed, withdrawn))
    }

    @Test fun aConfirmationMadeTogetherWithTheChangeDoesNotCoverIt() {
        val before = confirmed.copy(authorAcknowledged = false, professionalReview = ProfessionalReview())
        val onlyConfirmed = before.copy(authorAcknowledged = true)
        assertEquals(onlyConfirmed, clearStaleAcknowledgements(before, onlyConfirmed))

        val changedToo = onlyConfirmed.copy(analysis = "Análise")
        assertFalse(clearStaleAcknowledgements(before, changedToo).authorAcknowledged)
        assertEquals(setOf(authorAck), clearedAcknowledgements(before, changedToo))
    }
}
