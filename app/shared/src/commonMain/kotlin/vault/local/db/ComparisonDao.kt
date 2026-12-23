package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface ComparisonDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(comparison: Comparison)

    @Query("SELECT * FROM comparisons WHERE exitRoomId = :exitRoomId AND shotCategory = :shotCategory")
    suspend fun get(exitRoomId: String, shotCategory: String): Comparison?

    @Query("SELECT * FROM comparisons WHERE tenancyId = :tenancyId")
    suspend fun listForTenancy(tenancyId: String): List<Comparison>

    @Query(
        "SELECT comparisons.* FROM comparisons " +
            "JOIN rooms ON rooms.id = comparisons.exitRoomId " +
            "WHERE rooms.inspectionId = :exitInspectionId",
    )
    suspend fun listForExit(exitInspectionId: String): List<Comparison>

    // True when at least one exit Room still points at a stored entry Room.
    @Query(
        "SELECT EXISTS(SELECT 1 FROM rooms AS exitRoom " +
            "JOIN rooms AS entryRoom ON entryRoom.id = exitRoom.sourceRoomId " +
            "JOIN inspections AS entry ON entry.id = entryRoom.inspectionId " +
            "WHERE exitRoom.inspectionId = :exitInspectionId AND entry.kind = 'entry')",
    )
    suspend fun hasLinkedEntry(exitInspectionId: String): Boolean

    @Query("DELETE FROM comparisons WHERE exitRoomId = :exitRoomId AND shotCategory = :shotCategory")
    suspend fun delete(exitRoomId: String, shotCategory: String)
}
