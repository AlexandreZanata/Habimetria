package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

// Moves one DRAFT between a rental and a technical Inspection. The Tenancy
// link, the kind and the report profile change together or not at all.
@Dao
interface InspectionKindChangeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTenancy(tenancy: LocalTenancy)

    @Query(
        "UPDATE inspections SET kind = :kind, tenancyId = :tenancyId, propertyId = :propertyId " +
            "WHERE id = :inspectionId AND status = 'DRAFT'",
    )
    suspend fun relink(inspectionId: String, kind: String, tenancyId: String?, propertyId: String?): Int

    @Query("DELETE FROM tenancies WHERE id = :id AND NOT EXISTS (SELECT 1 FROM inspections WHERE tenancyId = :id)")
    suspend fun deleteUnusedTenancy(id: String)

    @Upsert
    suspend fun saveDetails(details: InspectionReportDetails)

    @Transaction
    suspend fun commit(changed: LocalInspection, added: LocalTenancy?, left: String?, details: InspectionReportDetails?) {
        if (added != null) insertTenancy(added)
        val rows = relink(changed.id, changed.kind, changed.tenancyId, changed.propertyId)
        check(rows == 1) { "inspection is no longer a draft" }
        if (left != null) deleteUnusedTenancy(left)
        if (details != null) saveDetails(details)
    }
}
