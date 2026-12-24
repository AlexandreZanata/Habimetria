package vault.local

import kotlinx.serialization.encodeToString

// Report data the user can fix, in form order. PROFILE is the only entry
// without an input: it marks a record the form cannot repair.
enum class ReportField {
    PROFILE, TOTAL_LENGTH,
    PURPOSE, INSPECTION_DATE,
    AUTHOR_NAME, AUTHOR_TITLE, COUNCIL, COUNCIL_STATE, REGISTRATION, CPF, EMAIL, PHONE,
    RESPONSIBILITY_REFERENCE, RESPONSIBILITY_DOCUMENT, RESPONSIBILITY_ACK,
    SCOPE, METHODS, LIMITATIONS,
    SUMMARY, ANALYSIS, CONCLUSIONS,
    REFERENCES, CONSULTATION_SOURCE, CONSULTATION_DATE,
    ATTRIBUTIONS_ACK, STANDARDS_ACK, AUTHOR_ACK,
}

enum class ReportIssueKind { MISSING, INVALID }

data class ReportIssue(val field: ReportField, val kind: ReportIssueKind)

// Collects every reason `validate(kind)` would refuse at sealing, so the
// interface can name each one. `validate` stays the authority; the parity
// test keeps both from drifting apart.
fun ReportDetails.issues(kind: String): List<ReportIssue> {
    val technical = profile == "technical"
    return buildList {
        fun missing(field: ReportField, absent: Boolean) { if (absent) add(ReportIssue(field, ReportIssueKind.MISSING)) }
        fun invalid(field: ReportField, wrong: Boolean) { if (wrong) add(ReportIssue(field, ReportIssueKind.INVALID)) }

        invalid(ReportField.PROFILE, photoLayout !in PHOTO_LAYOUTS || profile !in REPORT_PROFILES || (kind == "technical") != technical)
        invalid(ReportField.TOTAL_LENGTH, reportDetailsJson.encodeToString(this@issues).length > MAX_REPORT_DETAILS_LENGTH)
        invalid(ReportField.INSPECTION_DATE, context.inspectionDate.isNotBlank() && !validReportDate(context.inspectionDate))
        identification?.let {
            invalid(ReportField.CPF, !it.cpfAccepted())
            invalid(ReportField.EMAIL, !it.emailAccepted())
            invalid(ReportField.PHONE, !it.phoneAccepted())
        }
        invalid(ReportField.RESPONSIBILITY_DOCUMENT, responsibilityDocument?.wellFormed() == false)
        if (technical) {
            missing(ReportField.INSPECTION_DATE, context.inspectionDate.isBlank())
            missing(ReportField.PURPOSE, purpose.isBlank())
            missing(ReportField.AUTHOR_NAME, authorName.isBlank())
            missing(ReportField.AUTHOR_TITLE, authorTitle.isBlank())
            missing(ReportField.COUNCIL, !councilMatchesResponsibility())
            missing(ReportField.COUNCIL_STATE, councilState !in BRAZIL_STATES)
            missing(ReportField.REGISTRATION, registration.isBlank())
            missing(ReportField.RESPONSIBILITY_REFERENCE, responsibilityReference.isBlank())
            missing(ReportField.RESPONSIBILITY_DOCUMENT, responsibilityDocument == null)
            missing(ReportField.SCOPE, scope.isBlank())
            missing(ReportField.METHODS, methods.isBlank())
            missing(ReportField.LIMITATIONS, limitations.isBlank())
            missing(ReportField.SUMMARY, context.summary.isBlank())
            missing(ReportField.ANALYSIS, analysis.isBlank())
            missing(ReportField.CONCLUSIONS, conclusions.isBlank())
            missing(ReportField.REFERENCES, context.references.isBlank())
            addAll(professionalReview.issues())
            missing(ReportField.AUTHOR_ACK, !authorAcknowledged)
        }
    }.sortedBy { it.field }
}

private fun ProfessionalReview.issues(): List<ReportIssue> = buildList {
    fun add(field: ReportField, kind: ReportIssueKind, present: Boolean) { if (present) add(ReportIssue(field, kind)) }
    add(ReportField.RESPONSIBILITY_ACK, ReportIssueKind.MISSING, !registeredResponsibilityAcknowledged)
    add(ReportField.ATTRIBUTIONS_ACK, ReportIssueKind.MISSING, !attributionsAcknowledged)
    add(ReportField.STANDARDS_ACK, ReportIssueKind.MISSING, !standardsApplicabilityAcknowledged)
    add(ReportField.CONSULTATION_SOURCE, ReportIssueKind.MISSING, consultationSource.isBlank() && consultationDate.isNotBlank())
    add(ReportField.CONSULTATION_SOURCE, ReportIssueKind.INVALID, consultationSource.length > MAX_CONSULTATION_SOURCE_LENGTH)
    add(ReportField.CONSULTATION_DATE, ReportIssueKind.MISSING, consultationSource.isNotBlank() && consultationDate.isBlank())
    add(ReportField.CONSULTATION_DATE, ReportIssueKind.INVALID, consultationDate.isNotBlank() && !validReportDate(consultationDate))
}
