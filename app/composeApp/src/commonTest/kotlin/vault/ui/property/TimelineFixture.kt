package vault.ui.property

import vault.local.InspectionCard
import vault.local.JourneyStep
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.KIND_TECHNICAL
import vault.local.STATUS_DRAFT
import vault.local.STATUS_SEALED
import vault.local.db.LocalInspection

// `day` orders the Inspections; a SEALED one is concluded at noon.
internal fun card(kind: String, tenancy: String?, day: Int, sealed: Boolean): InspectionCard {
    val date = "2026-01-${day.toString().padStart(2, '0')}"
    return InspectionCard(
        inspection = LocalInspection(
            id = "$kind-$tenancy-$day", tenancyId = tenancy, kind = kind,
            status = if (sealed) STATUS_SEALED else STATUS_DRAFT,
            createdAtDevice = "${date}T10:00:00Z", sealedAtDevice = if (sealed) "${date}T12:00:00Z" else null,
            propertyId = "prop",
        ),
        propertyId = "prop", propertyLabel = "Rua das Flores, 120", propertyArchived = false, propertyPhotoPath = null,
        roomCount = 1, photoCount = 1, findingCount = 0, coveredShots = 1, requiredShots = 5,
        readyReportId = null, step = JourneyStep.PHOTOS, hasLinkedExit = false,
    )
}

internal fun entry(tenancy: String, day: Int, sealed: Boolean = true) = card(KIND_ENTRY, tenancy, day, sealed)

internal fun exit(tenancy: String, day: Int, sealed: Boolean = true) = card(KIND_EXIT, tenancy, day, sealed)

internal fun technical(day: Int, sealed: Boolean = true) = card(KIND_TECHNICAL, null, day, sealed)
