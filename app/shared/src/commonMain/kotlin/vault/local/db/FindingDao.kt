package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface FindingDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(finding: LocalFinding)

    @Query("SELECT * FROM findings WHERE id = :id")
    suspend fun get(id: String): LocalFinding?

    @Update
    suspend fun update(finding: LocalFinding)

    @Query("DELETE FROM findings WHERE id = :id")
    suspend fun delete(id: String)

    // Room order, photo order, then id: the order the PDF numbers them.
    // A null roomId reads the whole Inspection.
    @Query(
        "SELECT findings.id AS findingId, findings.roomId AS roomId, rooms.label AS roomLabel, " +
            "findings.evidenceId AS evidenceId, evidences.sequence AS evidenceSequence, " +
            "findings.preset AS code, finding_problems.label AS currentLabel, findings.note AS note " +
            "FROM findings " +
            "JOIN rooms ON rooms.id = findings.roomId " +
            "JOIN evidences ON evidences.id = findings.evidenceId " +
            "LEFT JOIN finding_problems ON finding_problems.code = findings.preset " +
            "WHERE rooms.inspectionId = :inspectionId AND (:roomId IS NULL OR rooms.id = :roomId) " +
            "ORDER BY rooms.sort, rooms.id, evidences.sequence, findings.id",
    )
    suspend fun listDetails(inspectionId: String, roomId: String?): List<FindingDetail>

    @Query("SELECT * FROM findings WHERE roomId = :roomId")
    suspend fun listForRoom(roomId: String): List<LocalFinding>

    @Transaction
    @Query("SELECT * FROM findings WHERE evidenceId = :evidenceId")
    suspend fun listForEvidence(evidenceId: String): List<LocalFinding>
}
