package vault.ui.data

import vault.local.PersonalIdentification
import vault.local.ProfessionalReview
import vault.local.ReportContext
import vault.local.ReportDetails
import vault.local.ReportField

// Every typed value of the report. `field` is set when the report can miss
// or refuse it.
internal enum class ReportInput(
    override val style: InputStyle,
    val field: ReportField?,
    override val read: (ReportDetails) -> String,
    override val write: (ReportDetails, String) -> ReportDetails,
) : FormInput<ReportDetails> {
    PARTICIPANTS(InputStyle.PEOPLE, null, { it.participants }, { d, t -> d.copy(participants = t) }),
    PURPOSE(InputStyle.SENTENCE, ReportField.PURPOSE, { it.purpose }, { d, t -> d.copy(purpose = t) }),
    INSPECTION_DATE(InputStyle.DATE, ReportField.INSPECTION_DATE, { it.context.inspectionDate }, { d, t -> d.context { copy(inspectionDate = t) } }),
    MUNICIPALITY(InputStyle.NAME, null, { it.propertyMunicipality }, { d, t -> d.copy(propertyMunicipality = t) }),
    PROPERTY_STATE(InputStyle.STATE, null, { it.propertyState }, { d, t -> d.copy(propertyState = t) }),
    CONTRACT(InputStyle.CODE, null, { it.context.contractReference }, { d, t -> d.context { copy(contractReference = t) } }),

    AUTHOR_NAME(InputStyle.NAME, ReportField.AUTHOR_NAME, { it.authorName }, { d, t -> d.copy(authorName = t) }),
    AUTHOR_TITLE(InputStyle.TITLE, ReportField.AUTHOR_TITLE, { it.authorTitle }, { d, t -> d.copy(authorTitle = t) }),
    AUTHOR_ROLE(InputStyle.SENTENCE, null, { it.authorRole }, { d, t -> d.copy(authorRole = t) }),
    COUNCIL_STATE(InputStyle.STATE, ReportField.COUNCIL_STATE, { it.councilState }, { d, t -> d.copy(councilState = t) }),
    REGISTRATION(InputStyle.CODE, ReportField.REGISTRATION, { it.registration }, { d, t -> d.copy(registration = t) }),
    ORGANIZATION(InputStyle.NAME, null, { it.context.organization }, { d, t -> d.context { copy(organization = t) } }),
    EMAIL(InputStyle.EMAIL, ReportField.EMAIL, { it.identification?.email.orEmpty() }, { d, t -> d.identity { copy(email = t) } }),
    PHONE(InputStyle.PHONE, ReportField.PHONE, { it.identification?.phone.orEmpty() }, { d, t -> d.identity { copy(phone = phoneToStore(t)) } }),
    CPF(InputStyle.CPF, ReportField.CPF, { it.identification?.cpf.orEmpty() }, { d, t -> d.identity { copy(cpf = cpfToStore(t)) } }),

    RESPONSIBILITY_REFERENCE(
        InputStyle.CODE, ReportField.RESPONSIBILITY_REFERENCE,
        { it.responsibilityReference }, { d, t -> d.copy(responsibilityReference = t) },
    ),

    SCOPE(InputStyle.LONG, ReportField.SCOPE, { it.scope }, { d, t -> d.copy(scope = t) }),
    METHODS(InputStyle.LONG, ReportField.METHODS, { it.methods }, { d, t -> d.copy(methods = t) }),
    LIMITATIONS(InputStyle.LONG, ReportField.LIMITATIONS, { it.limitations }, { d, t -> d.copy(limitations = t) }),
    DOCUMENTS_REVIEWED(InputStyle.LONG, null, { it.context.documentsReviewed }, { d, t -> d.context { copy(documentsReviewed = t) } }),

    SUMMARY(InputStyle.LONG, ReportField.SUMMARY, { it.context.summary }, { d, t -> d.context { copy(summary = t) } }),
    ANALYSIS(InputStyle.LONG, ReportField.ANALYSIS, { it.analysis }, { d, t -> d.copy(analysis = t) }),
    CONCLUSIONS(InputStyle.LONG, ReportField.CONCLUSIONS, { it.conclusions }, { d, t -> d.copy(conclusions = t) }),
    RECOMMENDATIONS(InputStyle.LONG, null, { it.recommendations }, { d, t -> d.copy(recommendations = t) }),

    REFERENCES(InputStyle.LONG, ReportField.REFERENCES, { it.context.references }, { d, t -> d.context { copy(references = t) } }),
    STANDARDS(InputStyle.LONG, null, { it.standards }, { d, t -> d.copy(standards = t) }),
    KEYWORDS(InputStyle.SENTENCE, null, { it.context.keywords }, { d, t -> d.context { copy(keywords = t) } }),
    CONSULTATION_SOURCE(
        InputStyle.SENTENCE, ReportField.CONSULTATION_SOURCE,
        { it.professionalReview.consultationSource }, { d, t -> d.review { copy(consultationSource = t) } },
    ),
    CONSULTATION_DATE(
        InputStyle.DATE, ReportField.CONSULTATION_DATE,
        { it.professionalReview.consultationDate }, { d, t -> d.review { copy(consultationDate = t) } },
    ),
    ;

    // Name used to point at one place of the form, shared with ReportField.
    val key: String get() = this.field?.name ?: name
}

private fun ReportDetails.context(update: ReportContext.() -> ReportContext) = copy(context = context.update())

private fun ReportDetails.identity(update: PersonalIdentification.() -> PersonalIdentification) =
    copy(identification = (identification ?: PersonalIdentification()).update())

internal fun ReportDetails.review(update: ProfessionalReview.() -> ProfessionalReview) =
    copy(professionalReview = professionalReview.update())
