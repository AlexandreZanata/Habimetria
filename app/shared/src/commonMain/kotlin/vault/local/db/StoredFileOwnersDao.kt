package vault.local.db

import androidx.room.Dao
import androidx.room.Query

// Which rows still own files on disk. Read only: OrphanSweep keeps every
// file that appears here. Originals of evidences and of occurrence photos
// share one folder, so their ids come from one query.
@Dao
interface StoredFileOwnersDao {
    @Query("SELECT id FROM evidences UNION SELECT id FROM occurrence_attachments")
    suspend fun photoIds(): List<String>

    @Query("SELECT id FROM reports")
    suspend fun reportIds(): List<String>

    @Query("SELECT id FROM properties")
    suspend fun propertyIds(): List<String>
}
