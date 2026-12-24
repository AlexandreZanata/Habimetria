package vault.local

import vault.local.db.LocalEvidence
import vault.local.db.LocalFinding
import vault.local.db.LocalInspection
import vault.local.db.LocalRoom

internal const val PLAN_CAPTURED_AT = "2026-12-22T18:30:00.123Z"
internal const val PLAN_ADDRESS = "Rua das Flores, 42, Apto 101 — Centro"

// photos: one shot category per photo; null is a photo without a category.
internal data class PlanRoom(val label: String, val photos: List<ShotCategory?>, val notApplicable: String = "")

// A Finding on the photo with this sequence.
internal data class PlanFinding(val photo: Int, val preset: String = "CRACK", val note: String? = null)

internal fun planModel(
    rooms: List<PlanRoom>,
    findings: List<PlanFinding> = emptyList(),
    details: ReportDetails = ReportDetails(),
    kind: String = KIND_ENTRY,
    address: String = PLAN_ADDRESS,
    evidence: (LocalEvidence) -> LocalEvidence = { it },
): PdfModel {
    var sequence = 0
    val evidences = rooms.flatMapIndexed { room, plan ->
        plan.photos.map { category -> evidence(planEvidence(++sequence, "r$room", category)) }
    }
    val input = ManifestInput(
        propertyId = "p1", address = address, tenancy = null,
        inspection = LocalInspection("i1", null, kind, STATUS_SEALED, PLAN_CAPTURED_AT, PLAN_CAPTURED_AT, "p1"),
        rooms = rooms.mapIndexed { index, plan -> LocalRoom("r$index", "i1", "k$index", plan.label, index, plan.notApplicable) },
        evidences = evidences,
        findings = findings.mapIndexed { index, finding ->
            LocalFinding("f${index.pdfNumber()}", evidences[finding.photo - 1].roomId!!, evidences[finding.photo - 1].id, finding.preset, finding.note)
        },
        sealedAtDevice = PLAN_CAPTURED_AT, details = details,
        photoDisplays = evidences.associate { it.id to PhotoDisplay(4000, 3000, 4000, 3000, 1) },
    )
    return buildPdfModel("rep_plan", address, input, "man_plan", "a".repeat(64), "key_plan") { 0 }
}

internal fun planEvidence(sequence: Int, roomId: String = "r0", category: ShotCategory? = ShotCategory.OVERVIEW) = LocalEvidence(
    id = "e$sequence", inspectionId = "i1", roomId = roomId, fileName = "e$sequence.bin", mime = "image/jpeg", size = 100,
    sha256 = sequence.toString().padStart(64, '0'), sequence = sequence, capturedAtDevice = PLAN_CAPTURED_AT, origin = "capture",
    shotCategory = category?.name, latitude = null, longitude = null, accuracyM = null,
    locationStatus = LocationStatus.DENIED.name, deviceUtcOffsetMinutes = -240,
)

// Line height of the real Manrope faces, taller than the default estimate.
internal object TallPdfMetrics : PdfTextMetrics {
    override fun lineHeight(kind: TextKind): Double = kind.size * 1.366
}

internal val landscapePhoto: (String) -> ImageDims? = { ImageDims(4000, 3000) }
internal val portraitPhoto: (String) -> ImageDims? = { ImageDims(3000, 4000) }

internal fun RenderPage.texts(): List<PageItem.Text> = items.filterIsInstance<PageItem.Text>()
internal fun List<RenderPage>.lines(): List<String> = flatMap { it.texts() }.map { it.text }
internal fun List<RenderPage>.printed(): String = lines().joinToString("\n")
internal fun List<RenderPage>.roomPages(): List<RenderPage> = filter { page -> page.items.any { it is PageItem.Photo } }
