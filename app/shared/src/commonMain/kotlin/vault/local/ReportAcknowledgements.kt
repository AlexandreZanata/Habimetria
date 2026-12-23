package vault.local

// A declaration is about the data it was made for. When that data changes
// the declaration no longer stands and has to be made again.

// The change may carry an acknowledgement with it; it stays only when
// nothing it declares changed in the same step.
fun clearStaleAcknowledgements(before: ReportDetails, after: ReportDetails): ReportDetails {
    val stale = staleAcknowledgements(before, after)
    val review = after.professionalReview
    return after.copy(
        authorAcknowledged = after.authorAcknowledged && ReportField.AUTHOR_ACK !in stale,
        professionalReview = review.copy(
            registeredResponsibilityAcknowledged = review.registeredResponsibilityAcknowledged && ReportField.RESPONSIBILITY_ACK !in stale,
            attributionsAcknowledged = review.attributionsAcknowledged && ReportField.ATTRIBUTIONS_ACK !in stale,
            standardsApplicabilityAcknowledged = review.standardsApplicabilityAcknowledged && ReportField.STANDARDS_ACK !in stale,
        ),
    )
}

// Acknowledgements that were given and must be confirmed again. The answer
// is the same for `after` as typed and for the cleaned result.
fun clearedAcknowledgements(before: ReportDetails, after: ReportDetails): Set<ReportField> {
    val given = before.acknowledged() + after.acknowledged()
    return staleAcknowledgements(before, after) intersect given
}

private fun staleAcknowledgements(before: ReportDetails, after: ReportDetails): Set<ReportField> {
    val declared = before.acknowledgedSubjects()
    return after.acknowledgedSubjects().filter { (field, subject) -> declared[field] != subject }.keys
}

// What each acknowledgement declares. ART or RRT follows the council.
private fun ReportDetails.acknowledgedSubjects(): Map<ReportField, Any> = mapOf(
    ReportField.RESPONSIBILITY_ACK to listOf(responsibilityDocument, responsibilityReference, responsibilityType, council),
    ReportField.ATTRIBUTIONS_ACK to listOf(council, councilState, registration, scope),
    ReportField.STANDARDS_ACK to listOf(scope, standards, context.references, propertyMunicipality, propertyState),
    ReportField.AUTHOR_ACK to printedContent(),
)

// Everything the PDF prints. Photo size is appearance, and ticking another
// acknowledgement changes no data, so neither asks the author again.
private fun ReportDetails.printedContent(): ReportDetails = copy(
    photoLayout = "", authorAcknowledged = false,
    professionalReview = professionalReview.copy(attributionsAcknowledged = false,
        registeredResponsibilityAcknowledged = false, standardsApplicabilityAcknowledged = false),
)

private fun ReportDetails.acknowledged(): Set<ReportField> = buildSet {
    if (professionalReview.registeredResponsibilityAcknowledged) add(ReportField.RESPONSIBILITY_ACK)
    if (professionalReview.attributionsAcknowledged) add(ReportField.ATTRIBUTIONS_ACK)
    if (professionalReview.standardsApplicabilityAcknowledged) add(ReportField.STANDARDS_ACK)
    if (authorAcknowledged) add(ReportField.AUTHOR_ACK)
}
