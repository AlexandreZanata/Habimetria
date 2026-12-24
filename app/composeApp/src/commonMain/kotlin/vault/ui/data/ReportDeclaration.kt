package vault.ui.data

import vault.local.ReportDetails
import vault.local.ReportField

// What the author states with a tick. Never prefilled and never inferred.
internal enum class ReportDeclaration(
    val field: ReportField,
    val read: (ReportDetails) -> Boolean,
    val write: (ReportDetails, Boolean) -> ReportDetails,
) {
    RESPONSIBILITY(
        ReportField.RESPONSIBILITY_ACK, { it.professionalReview.registeredResponsibilityAcknowledged },
        { d, on -> d.review { copy(registeredResponsibilityAcknowledged = on) } },
    ),
    ATTRIBUTIONS(
        ReportField.ATTRIBUTIONS_ACK, { it.professionalReview.attributionsAcknowledged },
        { d, on -> d.review { copy(attributionsAcknowledged = on) } },
    ),
    STANDARDS(
        ReportField.STANDARDS_ACK, { it.professionalReview.standardsApplicabilityAcknowledged },
        { d, on -> d.review { copy(standardsApplicabilityAcknowledged = on) } },
    ),
    AUTHOR(ReportField.AUTHOR_ACK, { it.authorAcknowledged }, { d, on -> d.copy(authorAcknowledged = on) }),
}
