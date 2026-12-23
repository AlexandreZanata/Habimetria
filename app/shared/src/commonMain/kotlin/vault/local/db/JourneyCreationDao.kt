package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Transaction

// Everything a new Inspection needs, in one transaction and FK order. A
// crash or a refused row leaves nothing behind, so a retry starts clean.
@Dao
interface JourneyCreationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProperty(property: LocalProperty)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTenancy(tenancy: LocalTenancy)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInspection(inspection: LocalInspection)

    // All or none: Room runs a list insert as one transaction.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRooms(rooms: List<LocalRoom>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDetails(details: InspectionReportDetails)

    // Null Property or Tenancy means the row already exists or does not apply.
    @Transaction
    suspend fun create(
        property: LocalProperty?,
        tenancy: LocalTenancy?,
        inspection: LocalInspection,
        rooms: List<LocalRoom>,
        details: InspectionReportDetails?,
    ) {
        if (property != null) insertProperty(property)
        if (tenancy != null) insertTenancy(tenancy)
        insertInspection(inspection)
        insertRooms(rooms)
        if (details != null) insertDetails(details)
    }
}
