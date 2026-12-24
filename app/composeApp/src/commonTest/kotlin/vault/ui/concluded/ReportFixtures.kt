package vault.ui.concluded

import vault.local.InspectionCard
import vault.local.JourneyStep
import vault.local.REPORT_READY
import vault.local.STATUS_SEALED
import vault.local.db.LocalInspection
import vault.local.db.LocalReport

internal fun report(id: String, version: Int = 1) = LocalReport(
    id = id, inspectionId = "insp", manifestId = "man", manifestSha256 = "aa", status = REPORT_READY,
    pdfSha256 = "bb", pdfFileName = "$id.pdf", receiptSignature = "cc", signerKeyId = "0011223344556677",
    algorithm = "ECDSA", hardwareBacked = true, createdAtDevice = "2026-12-22T18:00:00Z",
    completedAtDevice = "2026-12-22T18:30:00Z", versionNumber = version,
)

internal fun card(
    kind: String,
    tenancyId: String? = "ten",
    propertyId: String? = "prop",
    archived: Boolean = false,
    linkedExit: Boolean = false,
) = InspectionCard(
    inspection = LocalInspection("insp", tenancyId, kind, STATUS_SEALED, "2026-12-20T10:00:00Z", "2026-12-22T18:00:00Z"),
    propertyId = propertyId, propertyLabel = "Rua das Flores, 120", propertyArchived = archived, propertyPhotoPath = null,
    roomCount = 3, photoCount = 15, findingCount = 2, coveredShots = 15, requiredShots = 15,
    readyReportId = null, step = JourneyStep.REPORT, hasLinkedExit = linkedExit,
)
