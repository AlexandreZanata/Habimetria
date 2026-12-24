package vault.local

import kotlinx.serialization.encodeToString
import vault.local.db.InspectionReportDetails

// What a new Inspection already knows. City and state are one fact about the
// Property, so they travel together: typed now, else from the linked entry,
// else from the latest Inspection of the same Property. A linked exit also
// keeps who takes part, the contract and the company. Nothing that states
// something about one specific job is ever carried over.
fun initialReportDetails(
    kind: String,
    profile: AuthorProfile,
    sameProperty: ReportDetails?,
    entry: ReportDetails?,
    city: String,
    state: String,
    inspectionDate: String = "",
): ReportDetails {
    val (municipality, stateCode) = listOfNotNull(city.trim() to state.trim(), entry?.place(), sameProperty?.place())
        .firstOrNull { (first, second) -> first.isNotEmpty() || second.isNotEmpty() } ?: ("" to "")
    return defaultReportDetails(kind).copy(
        propertyMunicipality = municipality,
        propertyState = stateCode,
        participants = entry?.participants.orEmpty(),
        context = ReportContext(
            contractReference = entry?.context?.contractReference.orEmpty(),
            inspectionDate = inspectionDate,
            organization = entry?.context?.organization.orEmpty(),
        ),
    ).withProfile(profile, kind)
}

private fun ReportDetails.place(): Pair<String, String> = propertyMunicipality.trim() to propertyState.trim()

private fun defaultReportDetails(kind: String) =
    ReportDetails(profile = if (kind == KIND_TECHNICAL) "technical" else "rental")

// Draft row for the creation transaction. Null when nothing is known: a
// missing row already reads as the same default.
internal fun initialDetailsRow(inspectionId: String, kind: String, details: ReportDetails): InspectionReportDetails? {
    details.validate(kind, forSeal = false)
    if (details == defaultReportDetails(kind)) return null
    return InspectionReportDetails(inspectionId, reportDetailsJson.encodeToString(details))
}

// Calendar day on the device for an instant just taken: near midnight the UTC
// day would be the wrong one. Blank when the instant cannot be read.
internal fun deviceLocalDate(instantIso: String): String =
    formatDeviceDate(instantIso, deviceUtcOffsetMinutes())?.split('/')?.asReversed()?.joinToString("-").orEmpty()
