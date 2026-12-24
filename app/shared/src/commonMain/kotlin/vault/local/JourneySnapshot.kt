package vault.local

import vault.local.db.LocalEvidence
import vault.local.db.LocalInspection
import vault.local.db.LocalRoom
import vault.local.db.VaultDatabase

// Progress of one Room. photoCount includes photos outside coverage
// (Finding photos, categories later marked not applicable).
data class RoomProgress(
    val room: LocalRoom,
    val photoCount: Int,
    val findingCount: Int,
    // Photos per applicable category; a category without photos is absent.
    val covered: Map<ShotCategory, Int>,
    val notApplicable: Set<ShotCategory>,
    // Checklist order.
    val missing: List<ShotCategory>,
    // First guided photo, so the Room keeps the same picture while capture
    // goes on; any other photo only when there is no guided one.
    val preview: LocalEvidence?,
)

data class NextShot(val roomId: String, val category: ShotCategory)

// Everything the Photos and Review steps show, from SQL only: originals are
// never decoded here. The full photo check stays inside sealing.
data class JourneySnapshot(
    val inspection: LocalInspection,
    val propertyId: String?,
    // Nickname or address; "" when the chain is gone (UI shows fallback).
    val propertyLabel: String,
    val rooms: List<RoomProgress>,
    // Counts photos without a Room too, so it may exceed the Room sum.
    val photoCount: Int,
    val findingCount: Int,
    val step: JourneyStep,
    // Both null when nothing is missing, and always null once SEALED.
    val nextRoomId: String?,
    val nextCategory: ShotCategory?,
)

// Finishes the given Room first, then the following ones in order, then
// wraps to the Rooms before it. Without a Room it starts from the first.
fun nextShot(rooms: List<RoomProgress>, fromRoomId: String? = null): NextShot? {
    val start = rooms.indexOfFirst { it.room.id == fromRoomId }.coerceAtLeast(0)
    val target = (rooms.drop(start) + rooms.take(start)).firstOrNull { it.missing.isNotEmpty() }
    return target?.let { NextShot(it.room.id, it.missing.first()) }
}

class JourneySnapshotRepository(private val db: VaultDatabase) {

    // Four queries whatever the number of Rooms. Null when it is gone.
    suspend fun snapshot(inspectionId: String): JourneySnapshot? {
        val owned = db.inspectionProgressDao().ownedInspection(inspectionId) ?: return null
        val photos = db.evidenceDao().listForInspection(inspectionId)
        val photosByRoom = photos.groupBy { it.roomId }
        val findings = db.inspectionProgressDao().findingCounts(listOf(inspectionId))
            .associate { it.roomId to it.count }
        // Sort ties exist after a Room deletion; the report breaks them by id.
        val rooms = db.roomDao().listForInspection(inspectionId)
            .sortedWith(compareBy({ it.sort }, { it.id }))
            .map { roomProgress(it, photosByRoom[it.id].orEmpty(), findings[it.id] ?: 0) }
        val sealed = owned.inspection.status == STATUS_SEALED
        val next = if (sealed) null else nextShot(rooms)
        return JourneySnapshot(
            inspection = owned.inspection,
            propertyId = owned.ownerId,
            propertyLabel = owned.label(),
            rooms = rooms,
            photoCount = photos.size,
            findingCount = rooms.sumOf { it.findingCount },
            step = journeyStepFor(
                status = owned.inspection.status,
                roomCount = rooms.size,
                photoCount = photos.size,
                coveredShots = rooms.sumOf { it.covered.size },
                requiredShots = rooms.sumOf { it.covered.size + it.missing.size },
            ),
            nextRoomId = next?.roomId,
            nextCategory = next?.category,
        )
    }

    private fun roomProgress(room: LocalRoom, photos: List<LocalEvidence>, findingCount: Int): RoomProgress {
        val coverage = shotCoverage(room.naCategories, photos.groupingBy { it.shotCategory }.eachCount())
        return RoomProgress(
            room = room,
            photoCount = photos.size,
            findingCount = findingCount,
            covered = coverage.covered,
            notApplicable = coverage.notApplicable,
            missing = coverage.missing,
            preview = photos.firstOrNull { ShotCategory.parse(it.shotCategory) != null } ?: photos.firstOrNull(),
        )
    }
}
