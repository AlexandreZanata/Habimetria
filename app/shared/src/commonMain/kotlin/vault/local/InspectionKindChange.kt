package vault.local

import kotlinx.serialization.encodeToString
import vault.local.db.InspectionReportDetails
import vault.local.db.LocalInspection
import vault.local.db.LocalTenancy
import vault.local.db.VaultDatabase

// Corrects a wrong first answer without losing work: a DRAFT moves between
// entry and technical and keeps its Rooms, photos and typed report data.
class InspectionKindChange(private val db: VaultDatabase, private val profiles: AuthorProfileStore) {
    private val guard = LocalWriteGuard(db)

    suspend fun changeKind(inspectionId: String, kind: String): LocalInspection = localWrite {
        val current = guard.requireDraft(inspectionId)
        // An exit is bound to its entry's Rooms and comparison.
        if (kind !in CHANGEABLE_KINDS || current.kind !in CHANGEABLE_KINDS) {
            throw LocalValidationException("only entry and technical inspections change kind")
        }
        if (kind == current.kind) return@localWrite current
        val tenancy = current.tenancyId?.let { db.tenancyDao().get(it) }
        if (tenancy != null && LinkedExits(db).existing(tenancy.id) != null) {
            throw LocalValidationException("entry has a linked exit")
        }
        val propertyId = current.propertyId ?: tenancy?.propertyId
            ?: throw LocalValidationException("property link missing")
        val added = if (kind == KIND_ENTRY) LocalTenancy(newLocalId("ten"), propertyId, "entry", deviceNowIso()) else null
        val changed = current.copy(kind = kind, tenancyId = added?.id, propertyId = propertyId)
        db.inspectionKindChangeDao().commit(changed, added, left = tenancy?.id, details = detailsFor(changed))
        return@localWrite changed
    }

    // The report profile must match the kind or the draft could never be
    // saved or sealed again. Acknowledgements were given for the other
    // document, so they have to be confirmed again; typed text stays. A
    // rental does not keep the author defaults only a technical one gets.
    private suspend fun detailsFor(changed: LocalInspection): InspectionReportDetails? {
        val row = db.inspectionReportDetailsDao().get(changed.id) ?: return null
        val stored = reportDetailsJson.decodeFromString<ReportDetails>(row.json)
        val typed = if (changed.kind == KIND_TECHNICAL) stored else stored.withoutTechnicalDefaults(profiles.load())
        val moved = typed.copy(
            profile = if (changed.kind == KIND_TECHNICAL) "technical" else "rental",
            authorAcknowledged = false,
            professionalReview = typed.professionalReview.copy(
                attributionsAcknowledged = false,
                registeredResponsibilityAcknowledged = false,
                standardsApplicabilityAcknowledged = false,
            ),
        ).validate(changed.kind, forSeal = false)
        return row.copy(json = reportDetailsJson.encodeToString(moved))
    }
}

private val CHANGEABLE_KINDS = setOf(KIND_ENTRY, KIND_TECHNICAL)
