package vault.local.db

import androidx.room.Dao
import androidx.room.Query

// Bulk reads for the Property timeline: two queries for any number of
// Occurrences. rowid keeps insertion order when two share a timestamp.
@Dao
interface OccurrenceRowDao {
    @Query("SELECT * FROM occurrences WHERE propertyId = :propertyId ORDER BY createdAtDevice DESC, rowid DESC")
    suspend fun occurrences(propertyId: String): List<LocalOccurrence>

    @Query(
        "SELECT occurrence_attachments.* FROM occurrence_attachments " +
            "JOIN occurrences ON occurrences.id = occurrence_attachments.occurrenceId " +
            "WHERE occurrences.propertyId = :propertyId " +
            "ORDER BY occurrence_attachments.capturedAtDevice ASC, occurrence_attachments.rowid ASC",
    )
    suspend fun attachments(propertyId: String): List<OccurrenceAttachment>
}
