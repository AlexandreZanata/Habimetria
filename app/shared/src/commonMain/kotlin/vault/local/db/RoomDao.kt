package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface RoomDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(room: LocalRoom)

    @Update
    suspend fun update(room: LocalRoom)

    @Query("SELECT * FROM rooms WHERE id = :id")
    suspend fun get(id: String): LocalRoom?

    @Query("SELECT * FROM rooms WHERE inspectionId = :inspectionId ORDER BY sort ASC")
    suspend fun listForInspection(inspectionId: String): List<LocalRoom>

    // All or none: Room runs a list update as one transaction.
    @Update
    suspend fun updateAll(rooms: List<LocalRoom>)

    @Query("DELETE FROM rooms WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM comparisons WHERE exitRoomId = :exitRoomId")
    suspend fun deleteTags(exitRoomId: String)

    @Query("DELETE FROM visual_diffs WHERE exitRoomId = :exitRoomId")
    suspend fun deleteDiffs(exitRoomId: String)

    // Tags and diffs name the Room by id, without a foreign key. Without
    // their Room they would block the entry and its Property forever.
    @Transaction
    suspend fun deleteWithComparisons(id: String) {
        deleteTags(id)
        deleteDiffs(id)
        delete(id)
    }

    @Query(
        "SELECT inspectionId AS inspectionId, COUNT(*) AS count FROM rooms " +
            "WHERE inspectionId IN (:inspectionIds) GROUP BY inspectionId",
    )
    suspend fun countsForInspections(inspectionIds: List<String>): List<RoomCount>
}
