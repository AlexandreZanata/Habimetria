package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Transaction

// All rows of one legacy queue import, or none: a crash midway must not
// leave a second Property behind on the next start.
@Dao
interface QueueImportDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProperty(property: LocalProperty)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTenancy(tenancy: LocalTenancy)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInspection(inspection: LocalInspection)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRooms(rooms: List<LocalRoom>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvidences(evidences: List<LocalEvidence>)

    @Transaction
    suspend fun commit(
        property: LocalProperty,
        tenancy: LocalTenancy,
        inspection: LocalInspection,
        rooms: List<LocalRoom>,
        evidences: List<LocalEvidence>,
    ) {
        insertProperty(property)
        insertTenancy(tenancy)
        insertInspection(inspection)
        insertRooms(rooms)
        insertEvidences(evidences)
    }
}
