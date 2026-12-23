package vault.ui.data

import vault.local.KIND_ENTRY
import vault.local.KIND_TECHNICAL
import vault.local.PersonalIdentification
import vault.local.ProfessionalReview
import vault.local.ReportContext
import vault.local.ReportDetails
import vault.local.ResponsibilityDocument

internal val pdf = ResponsibilityDocument(id = "doc_1", name = "art.pdf", size = 2048, sha256 = "ab".repeat(32))

internal val completeTechnical = ReportDetails(
    profile = "technical", purpose = "Laudo cautelar", authorName = "Ana Souza", authorTitle = "Arquiteta e urbanista",
    council = "CAU", councilState = "MT", registration = "A12345-6", responsibilityType = "RRT",
    responsibilityReference = "RRT 10203040", responsibilityDocument = pdf, scope = "Apartamento", methods = "Visual",
    limitations = "Sem ensaios", analysis = "Fissura na sala", conclusions = "Uso normal", authorAcknowledged = true,
    context = ReportContext(inspectionDate = "2026-12-22", summary = "Resumo", references = "NBR 16747"),
    professionalReview = ProfessionalReview(
        attributionsAcknowledged = true, registeredResponsibilityAcknowledged = true, standardsApplicabilityAcknowledged = true,
    ),
)

internal val rental = ReportDetails()

internal fun technicalDraft(details: ReportDetails = completeTechnical, onChange: (ReportDetails) -> Unit = {}) =
    ReportDraft(KIND_TECHNICAL, details, onChange)

internal fun rentalDraft(details: ReportDetails = rental, onChange: (ReportDetails) -> Unit = {}) =
    ReportDraft(KIND_ENTRY, details, onChange)

internal fun contact(cpf: String = "", email: String = "", phone: String = "") =
    PersonalIdentification(cpf = cpf, email = email, phone = phone)
