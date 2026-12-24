package vault.local

import vault.local.db.LocalRoom
import vault.local.db.VaultDatabase
import vault.rooms.RoomCoverage

// Coverage of one Room, in checklist order. covered holds photos per
// applicable category and skips the ones without photos.
data class ShotCoverage(
    val notApplicable: Set<ShotCategory>,
    val required: List<ShotCategory>,
    val covered: Map<ShotCategory, Int>,
) {
    val missing: List<ShotCategory> get() = required.filter { it !in covered }
}

// The only coverage rule: screens, cards and the seal check all use it, so
// they cannot disagree. Keys are stored shotCategory values; unknown or null
// ones are photos outside coverage.
fun shotCoverage(naCategories: String, photosByCategory: Map<String?, Int>): ShotCoverage {
    val required = applicableCategories(naCategories)
    val covered = required.mapNotNull { category ->
        photosByCategory[category.name]?.takeIf { it > 0 }?.let { category to it }
    }.toMap()
    return ShotCoverage(parseNaCategories(naCategories), required, covered)
}

// Coverage over distinct shot categories per room. Repeated photos of the
// same category never inflate completion; explicit N/A shrinks the target.
class VaultCoverage(private val db: VaultDatabase) {

    suspend fun roomCoverage(roomId: String): RoomCoverage {
        val room = db.roomDao().get(roomId)
            ?: throw LocalValidationException("room not found")
        val coverage = coverageOf(room)
        return RoomCoverage(
            roomKey = room.roomKey,
            required = coverage.required.map { it.name },
            captured = coverage.covered.keys.map { it.name }.toSet(),
        )
    }

    suspend fun inspectionCoverage(inspectionId: String): Int {
        val rooms = db.roomDao().listForInspection(inspectionId)
        if (rooms.isEmpty()) return 0
        return rooms.map { roomCoverage(it.id).percent() }.average().toInt()
    }

    suspend fun missingCategories(roomId: String): List<ShotCategory> {
        val room = db.roomDao().get(roomId)
            ?: throw LocalValidationException("room not found")
        return coverageOf(room).missing
    }

    private suspend fun coverageOf(room: LocalRoom): ShotCoverage =
        shotCoverage(room.naCategories, db.evidenceDao().listForRoom(room.id).groupingBy { it.shotCategory }.eachCount())
}
