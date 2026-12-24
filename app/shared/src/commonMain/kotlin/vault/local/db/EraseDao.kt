package vault.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

// Every row of every table, children before parents, all or nothing.
// A new table must be added here; EraseEverythingTest compares this list
// with the real schema.
@Dao
interface EraseDao {
    @Query("DELETE FROM findings") suspend fun findings()
    @Query("DELETE FROM reports") suspend fun reports()
    @Query("DELETE FROM manifests") suspend fun manifests()
    @Query("DELETE FROM evidences") suspend fun evidences()
    @Query("DELETE FROM rooms") suspend fun rooms()
    @Query("DELETE FROM inspection_report_details") suspend fun reportDetails()
    @Query("DELETE FROM inspections") suspend fun inspections()
    @Query("DELETE FROM tenancies") suspend fun tenancies()
    @Query("DELETE FROM occurrence_attachments") suspend fun occurrenceAttachments()
    @Query("DELETE FROM occurrences") suspend fun occurrences()
    @Query("DELETE FROM properties") suspend fun properties()
    @Query("DELETE FROM comparisons") suspend fun comparisons()
    @Query("DELETE FROM visual_diffs") suspend fun visualDiffs()
    @Query("DELETE FROM ai_suggestions") suspend fun aiSuggestions()
    @Query("DELETE FROM mirror_links") suspend fun mirrorLinks()
    @Query("DELETE FROM trusted_issuers") suspend fun trustedIssuers()
    @Query("DELETE FROM finding_problems") suspend fun findingProblems()
    @Query("DELETE FROM room_presets") suspend fun roomPresets()

    @Query("SELECT COUNT(*) FROM properties")
    suspend fun propertyCount(): Int

    @Transaction
    suspend fun eraseAll() {
        findings()
        reports()
        manifests()
        evidences()
        rooms()
        reportDetails()
        inspections()
        tenancies()
        occurrenceAttachments()
        occurrences()
        properties()
        comparisons()
        visualDiffs()
        aiSuggestions()
        mirrorLinks()
        trustedIssuers()
        findingProblems()
        roomPresets()
    }
}
