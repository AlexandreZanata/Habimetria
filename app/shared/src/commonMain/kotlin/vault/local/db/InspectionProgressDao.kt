package vault.local.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query

// Inspection with the Property that owns it, directly or through Tenancy.
// ownerId is null only when that chain is gone.
data class OwnedInspection(
    @Embedded val inspection: LocalInspection,
    val ownerId: String?,
    val ownerNickname: String?,
    val ownerAddress: String?,
    val ownerArchived: Boolean,
    val ownerPhotoPath: String?,
    val hasLinkedExit: Boolean,
) {
    fun label(): String = ownerNickname?.takeIf { it.isNotBlank() } ?: ownerAddress.orEmpty()
}

data class PropertySearchLabel(val id: String, val nickname: String, val address: String)

data class RoomTarget(val id: String, val inspectionId: String, val naCategories: String)

// roomId and shotCategory are nullable: such photos count, but never cover.
data class PhotoCount(val inspectionId: String, val roomId: String?, val shotCategory: String?, val count: Int)

data class FindingCount(val inspectionId: String, val roomId: String, val count: Int)

data class ReadyReport(val id: String, val inspectionId: String)

private const val OWNED_INSPECTIONS =
    "SELECT i.*, p.id AS ownerId, p.nickname AS ownerNickname, p.address AS ownerAddress, " +
        "COALESCE(p.archived, 0) AS ownerArchived, p.photoPath AS ownerPhotoPath, " +
        "(i.kind = 'entry' AND EXISTS (SELECT 1 FROM inspections x " +
        "WHERE x.tenancyId = i.tenancyId AND x.kind = 'exit')) AS hasLinkedExit " +
        "FROM inspections i LEFT JOIN tenancies t ON t.id = i.tenancyId " +
        "LEFT JOIN properties p ON p.id = COALESCE(i.propertyId, t.propertyId) "

// Bulk reads behind the cards and the journey snapshot. Manifests are never
// joined: one canonicalJson may reach megabytes and no card needs it.
@Dao
interface InspectionProgressDao {
    @Query("$OWNED_INSPECTIONS WHERE i.id = :inspectionId")
    suspend fun ownedInspection(inspectionId: String): OwnedInspection?

    // Device timestamps share one UTC format, so text order is time order.
    // rowid keeps equal timestamps stable between pages, later insert first.
    @Query(
        OWNED_INSPECTIONS +
            "WHERE (:status IS NULL OR i.status = :status) " +
            "AND (:anyProperty OR p.id IN (:propertyIds)) " +
            "ORDER BY CASE WHEN i.status = 'SEALED' THEN COALESCE(i.sealedAtDevice, i.createdAtDevice) " +
            "ELSE MAX(i.createdAtDevice, COALESCE((SELECT MAX(e.capturedAtDevice) FROM evidences e " +
            "WHERE e.inspectionId = i.id), '')) END DESC, i.rowid DESC LIMIT :limit OFFSET :offset",
    )
    suspend fun pageByActivity(
        status: String?,
        anyProperty: Boolean,
        propertyIds: List<String>,
        limit: Int,
        offset: Int,
    ): List<OwnedInspection>

    @Query("$OWNED_INSPECTIONS WHERE p.id = :propertyId ORDER BY i.createdAtDevice DESC, i.rowid DESC")
    suspend fun listForProperty(propertyId: String): List<OwnedInspection>

    @Query("SELECT id, nickname, address FROM properties")
    suspend fun propertySearchLabels(): List<PropertySearchLabel>

    @Query("SELECT id, inspectionId, naCategories FROM rooms WHERE inspectionId IN (:inspectionIds)")
    suspend fun roomTargets(inspectionIds: List<String>): List<RoomTarget>

    @Query(
        "SELECT inspectionId, roomId, shotCategory, COUNT(*) AS count FROM evidences " +
            "WHERE inspectionId IN (:inspectionIds) GROUP BY inspectionId, roomId, shotCategory",
    )
    suspend fun photoCounts(inspectionIds: List<String>): List<PhotoCount>

    @Query(
        "SELECT rooms.inspectionId AS inspectionId, findings.roomId AS roomId, COUNT(*) AS count " +
            "FROM findings JOIN rooms ON rooms.id = findings.roomId " +
            "WHERE rooms.inspectionId IN (:inspectionIds) GROUP BY rooms.inspectionId, findings.roomId",
    )
    suspend fun findingCounts(inspectionIds: List<String>): List<FindingCount>

    // Oldest version first, same tie-breaks as ReportDao.listForManifest.
    @Query(
        "SELECT id, inspectionId FROM reports WHERE status = 'READY' AND inspectionId IN (:inspectionIds) " +
            "ORDER BY versionNumber ASC, createdAtDevice ASC, id ASC",
    )
    suspend fun readyReports(inspectionIds: List<String>): List<ReadyReport>
}
