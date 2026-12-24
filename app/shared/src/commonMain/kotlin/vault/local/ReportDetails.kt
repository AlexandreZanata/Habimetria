package vault.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import vault.local.db.InspectionReportDetails
import vault.local.db.VaultDatabase

// User declarations reviewed before sealing; never verified civil identity.
@Serializable
data class ReportDetails(
    val profile: String = "rental",
    val authorName: String = "",
    val authorTitle: String = "",
    val authorRole: String = "",
    val propertyMunicipality: String = "",
    val propertyState: String = "",
    val photoLayout: String = "standard",
    val participants: String = "",
    val purpose: String = "",
    val scope: String = "",
    val methods: String = "",
    val limitations: String = "",
    val analysis: String = "",
    val conclusions: String = "",
    val recommendations: String = "",
    val council: String = "",
    val councilState: String = "",
    val registration: String = "",
    val responsibilityType: String = "",
    val responsibilityReference: String = "",
    val standards: String = "",
    val authorAcknowledged: Boolean = false,
    val responsibilityDocument: ResponsibilityDocument? = null,
    val identification: PersonalIdentification? = null,
    val context: ReportContext = ReportContext(),
    val professionalReview: ProfessionalReview = ProfessionalReview(),
) {
    fun validate(kind: String, forSeal: Boolean = true): ReportDetails {
        require(photoLayout in PHOTO_LAYOUTS) { "unsupported photo layout" }
        require(profile in REPORT_PROFILES) { "unsupported report profile" }
        require((kind == "technical") == (profile == "technical")) { "report profile does not match inspection" }
        require(reportDetailsJson.encodeToString(this).length <= MAX_REPORT_DETAILS_LENGTH) { "report details too long" }
        identification?.validate()
        context.validate(profile == "technical" && forSeal)
        responsibilityDocument?.let { require(it.wellFormed()) { "invalid responsibility document" } }
        if (profile == "technical" && forSeal) {
            professionalReview.validate()
            require(listOf(authorName, authorTitle, purpose, scope, methods, limitations, analysis, conclusions,
                registration, responsibilityReference).all { it.isNotBlank() }) { "complete professional report details" }
            require(councilState in BRAZIL_STATES) { "invalid council state" }
            require(councilMatchesResponsibility()) { "council and ART/RRT mismatch" }
            require(responsibilityDocument != null) { "ART/RRT document required" }
            require(authorAcknowledged) { "author acknowledgement required" }
        }
        return this
    }

    internal fun councilMatchesResponsibility(): Boolean =
        (council == "CREA" && responsibilityType == "ART") || (council == "CAU" && responsibilityType == "RRT")
}

internal val PHOTO_LAYOUTS = listOf("standard", "detail")
internal val REPORT_PROFILES = listOf("rental", "technical")
internal const val MAX_REPORT_DETAILS_LENGTH = 100_000
val BRAZIL_STATES: Set<String> = setOf("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS",
    "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO")
internal val reportDetailsJson = Json { encodeDefaults = true }

class ReportDetailsRepository(private val db: VaultDatabase) {
    suspend fun frozen(inspectionId: String): ReportDetails = db.manifestDao().getByInspection(inspectionId)?.let { manifestSnapshot(it).details } ?: get(inspectionId)

    suspend fun get(inspectionId: String): ReportDetails {
        val row = db.inspectionReportDetailsDao().get(inspectionId)
        return row?.let { reportDetailsJson.decodeFromString<ReportDetails>(it.json) }
            ?: ReportDetails(profile = if (db.inspectionDao().get(inspectionId)?.kind == "technical") "technical" else "rental")
    }

    suspend fun save(inspectionId: String, details: ReportDetails) = localWrite { saveLocked(inspectionId, details) }

    internal suspend fun saveLocked(inspectionId: String, details: ReportDetails) {
        val inspection = LocalWriteGuard(db).requireDraft(inspectionId)
        details.validate(inspection.kind, forSeal = false)
        // Text cut inside an emoji leaves half a character, and the database
        // would merge it with the closing quote: the record becomes unreadable.
        val json = reportDetailsJson.encodeToString(details).encodeToByteArray().decodeToString()
        db.inspectionReportDetailsDao().save(InspectionReportDetails(inspectionId, json))
    }
}
