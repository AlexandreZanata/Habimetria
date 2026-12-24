package vault.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportIssuesTest {
    private val document = ResponsibilityDocument("responsibility_1", "rrt.pdf", 10, "a".repeat(64))
    private val complete = ReportDetails(
        profile = "technical", authorName = "Ana", authorTitle = "Arquiteta", purpose = "Recebimento",
        scope = "Sala", methods = "Visual", limitations = "Forro", analysis = "Análise", conclusions = "Conclusões",
        council = "CAU", councilState = "MT", registration = "A1", responsibilityType = "RRT",
        responsibilityReference = "1", authorAcknowledged = true, responsibilityDocument = document,
        context = ReportContext(inspectionDate = "2026-12-22", summary = "Resumo", references = "Referência"),
        professionalReview = ProfessionalReview(true, true, true),
    )

    // One change per rule: each must be named by exactly one field.
    private val technicalChanges: List<Pair<ReportField, ReportDetails>> = listOf(
        ReportField.PURPOSE to complete.copy(purpose = " "),
        ReportField.INSPECTION_DATE to complete.copy(context = complete.context.copy(inspectionDate = "")),
        ReportField.INSPECTION_DATE to complete.copy(context = complete.context.copy(inspectionDate = "2026-02-30")),
        ReportField.AUTHOR_NAME to complete.copy(authorName = ""),
        ReportField.AUTHOR_TITLE to complete.copy(authorTitle = ""),
        ReportField.COUNCIL to complete.copy(council = ""),
        ReportField.COUNCIL to complete.copy(council = "CREA"),
        ReportField.COUNCIL_STATE to complete.copy(councilState = "XX"),
        ReportField.COUNCIL_STATE to complete.copy(councilState = ""),
        ReportField.REGISTRATION to complete.copy(registration = ""),
        ReportField.CPF to complete.copy(identification = PersonalIdentification(cpf = "111")),
        ReportField.EMAIL to complete.copy(identification = PersonalIdentification(email = "ana@")),
        ReportField.PHONE to complete.copy(identification = PersonalIdentification(phone = "9".repeat(41))),
        ReportField.RESPONSIBILITY_REFERENCE to complete.copy(responsibilityReference = ""),
        ReportField.RESPONSIBILITY_DOCUMENT to complete.copy(responsibilityDocument = null),
        ReportField.RESPONSIBILITY_DOCUMENT to complete.copy(responsibilityDocument = document.copy(size = 0)),
        ReportField.RESPONSIBILITY_ACK to complete.copy(professionalReview = ProfessionalReview(true, false, true)),
        ReportField.SCOPE to complete.copy(scope = ""),
        ReportField.METHODS to complete.copy(methods = ""),
        ReportField.LIMITATIONS to complete.copy(limitations = ""),
        ReportField.SUMMARY to complete.copy(context = complete.context.copy(summary = "")),
        ReportField.ANALYSIS to complete.copy(analysis = ""),
        ReportField.CONCLUSIONS to complete.copy(conclusions = ""),
        ReportField.REFERENCES to complete.copy(context = complete.context.copy(references = "")),
        ReportField.CONSULTATION_DATE to complete.copy(professionalReview = complete.professionalReview.copy(consultationSource = "CAU/MT")),
        ReportField.CONSULTATION_SOURCE to complete.copy(professionalReview = complete.professionalReview.copy(consultationDate = "2026-12-01")),
        ReportField.CONSULTATION_DATE to complete.copy(professionalReview = complete.professionalReview.copy(consultationSource = "CAU/MT", consultationDate = "2026-13-01")),
        ReportField.CONSULTATION_SOURCE to complete.copy(professionalReview = complete.professionalReview.copy(consultationSource = "x".repeat(1001), consultationDate = "2026-12-01")),
        ReportField.ATTRIBUTIONS_ACK to complete.copy(professionalReview = ProfessionalReview(false, true, true)),
        ReportField.STANDARDS_ACK to complete.copy(professionalReview = ProfessionalReview(true, true, false)),
        ReportField.AUTHOR_ACK to complete.copy(authorAcknowledged = false),
        ReportField.TOTAL_LENGTH to complete.copy(analysis = "x".repeat(100_001)),
        ReportField.PROFILE to complete.copy(photoLayout = "poster"),
    )

    @Test fun eachRefusedRuleNamesItsOwnField() {
        assertEquals(emptyList(), complete.issues("technical"))
        technicalChanges.forEach { (field, details) ->
            assertEquals(listOf(field), details.issues("technical").map { it.field }, "expected only $field")
        }
        assertEquals(ReportField.entries.toSet(), technicalChanges.map { it.first }.toSet())
    }

    @Test fun issuesAgreeWithSealValidationForEveryKind() {
        val rental = ReportDetails()
        val samples = technicalChanges.map { it.second } + complete + ReportDetails(profile = "technical") + rental +
            technicalChanges.map { it.second.copy(profile = "rental") } + rental.copy(profile = "other")
        samples.forEach { details ->
            listOf("entry", "exit", "technical").forEach { kind ->
                val accepted = runCatching { details.validate(kind) }.isSuccess
                assertEquals(accepted, details.issues(kind).isEmpty(), "kind=$kind profile=${details.profile} issues=${details.issues(kind)}")
            }
        }
    }

    @Test fun anEmptyTechnicalReportListsEverythingInFormOrder() {
        val fields = ReportDetails(profile = "technical").issues("technical").map { it.field }
        assertEquals(fields.sorted(), fields)
        assertEquals(20, fields.size)
        assertTrue(ReportDetails().issues("entry").isEmpty(), "a rental report has no mandatory personal data")
    }
}
