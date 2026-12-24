package vault.local

import vault.local.db.LocalInspection
import vault.local.db.OwnedInspection
import vault.local.db.VaultDatabase

// One row of the Vistorias home or of a Property timeline: what it is, how
// far it got and which Report can be shared. Kind and conclusion date come
// from the Inspection itself.
data class InspectionCard(
    val inspection: LocalInspection,
    val propertyId: String?,
    // Nickname or address; "" when the chain is gone (UI shows fallback).
    val propertyLabel: String,
    val propertyArchived: Boolean,
    val propertyPhotoPath: String?,
    val roomCount: Int,
    val photoCount: Int,
    val findingCount: Int,
    val coveredShots: Int,
    val requiredShots: Int,
    // Newest READY version: a failed or cancelled later one never hides it.
    val readyReportId: String?,
    val step: JourneyStep,
    // An exit, DRAFT or SEALED, exists for the same Tenancy. Entry only.
    val hasLinkedExit: Boolean,
)

class InspectionCardRepository(private val db: VaultDatabase) {

    // Most recent activity first: conclusion time for SEALED, latest photo or
    // creation for DRAFT. The search reads every Property label (three short
    // columns) and only then pages in SQL, so no old Inspection is missed.
    // A larger limit is honoured, never cut: a list that grows by asking for
    // more rows would otherwise stop short without saying so.
    suspend fun cards(
        status: String? = null,
        query: String? = null,
        limit: Int = 100,
        offset: Int = 0,
    ): List<InspectionCard> {
        val terms = searchKey(query.orEmpty()).split(' ').filter { it.isNotEmpty() }
        val matching = if (terms.isEmpty()) emptyList() else propertiesMatching(terms)
        if (terms.isNotEmpty() && matching.isEmpty()) return emptyList()
        return toCards(
            db.inspectionProgressDao().pageByActivity(
                status = status, anyProperty = terms.isEmpty(), propertyIds = matching,
                limit = limit.coerceAtLeast(1), offset = offset.coerceAtLeast(0),
            ),
        )
    }

    suspend fun card(inspectionId: String): InspectionCard? =
        toCards(listOfNotNull(db.inspectionProgressDao().ownedInspection(inspectionId))).singleOrNull()

    // Every Inspection of the Property, through its Tenancies or directly,
    // newest first by creation so new photos never reorder the history.
    suspend fun forProperty(propertyId: String): List<InspectionCard> =
        toCards(db.inspectionProgressDao().listForProperty(propertyId))

    private suspend fun propertiesMatching(terms: List<String>): List<String> =
        db.inspectionProgressDao().propertySearchLabels().filter { property ->
            val key = searchKey("${property.nickname} ${property.address}")
            terms.all { it in key }
        }.map { it.id }

    // Four bulk queries for any number of rows; never per row, no manifests.
    private suspend fun toCards(rows: List<OwnedInspection>): List<InspectionCard> {
        if (rows.isEmpty()) return emptyList()
        val dao = db.inspectionProgressDao()
        val ids = rows.map { it.inspection.id }
        val rooms = dao.roomTargets(ids).groupBy { it.inspectionId }
        val photos = dao.photoCounts(ids).groupBy { it.inspectionId }
        val findings = dao.findingCounts(ids).groupBy { it.inspectionId }
        // Ascending versions: the newest READY one is written last and wins.
        val ready = dao.readyReports(ids).associate { it.inspectionId to it.id }
        return rows.map { row ->
            val id = row.inspection.id
            val counts = photos[id].orEmpty()
            val countsByRoom = counts.groupBy { it.roomId }
            val coverage = rooms[id].orEmpty().map { room ->
                shotCoverage(room.naCategories, countsByRoom[room.id].orEmpty().associate { it.shotCategory to it.count })
            }
            val photoCount = counts.sumOf { it.count }
            val covered = coverage.sumOf { it.covered.size }
            val required = coverage.sumOf { it.required.size }
            InspectionCard(
                inspection = row.inspection,
                propertyId = row.ownerId,
                propertyLabel = row.label(),
                propertyArchived = row.ownerArchived,
                propertyPhotoPath = row.ownerPhotoPath,
                roomCount = coverage.size,
                photoCount = photoCount,
                findingCount = findings[id].orEmpty().sumOf { it.count },
                coveredShots = covered,
                requiredShots = required,
                readyReportId = ready[id],
                step = journeyStepFor(row.inspection.status, coverage.size, photoCount, covered, required),
                hasLinkedExit = row.hasLinkedExit,
            )
        }
    }
}

// SQLite LOWER only folds ASCII, so both sides are compared in Kotlin.
// Punctuation separates words: "flores 42" finds "Rua das Flores, 42".
private fun searchKey(text: String): String =
    comparableText(text).map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
