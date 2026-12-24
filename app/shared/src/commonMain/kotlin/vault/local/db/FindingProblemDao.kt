package vault.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import vault.local.LocalValidationException
import vault.local.ProblemRemoval

@Dao
interface FindingProblemDao {
    @Query("SELECT * FROM finding_problems ORDER BY builtin DESC, label ASC")
    suspend fun listAll(): List<LocalFindingProblem>

    @Query("SELECT * FROM finding_problems WHERE active = 1 ORDER BY builtin DESC, label ASC")
    suspend fun listActive(): List<LocalFindingProblem>

    @Query("SELECT * FROM finding_problems WHERE code = :code")
    suspend fun get(code: String): LocalFindingProblem?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(row: LocalFindingProblem)

    @Query("UPDATE finding_problems SET active = :active WHERE code = :code")
    suspend fun setActive(code: String, active: Boolean): Int

    @Query("DELETE FROM finding_problems WHERE code = :code AND builtin = 0")
    suspend fun deleteCustom(code: String): Int

    // Draft and sealed Findings both count: older Manifests hold no frozen
    // name, so their records still read it from this table.
    @Query("SELECT COUNT(*) FROM findings WHERE preset = :code")
    suspend fun countUses(code: String): Int

    @Query("SELECT COUNT(*) FROM finding_problems WHERE active = 1 AND code != :code")
    suspend fun countOtherActive(code: String): Int

    // The use check and the write share one transaction, so a Finding
    // cannot appear between them and lose its name.
    @Transaction
    suspend fun removeCustom(code: String): ProblemRemoval {
        val row = get(code)
        if (row == null || row.builtin) throw LocalValidationException("custom problem not found")
        if (row.active && countOtherActive(code) == 0) {
            throw LocalValidationException("at least one problem stays active")
        }
        if (countUses(code) > 0) {
            setActive(code, false)
            return ProblemRemoval.HIDDEN
        }
        deleteCustom(code)
        return ProblemRemoval.DELETED
    }
}
