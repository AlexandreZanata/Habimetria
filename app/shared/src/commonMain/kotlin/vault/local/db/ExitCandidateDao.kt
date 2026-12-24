package vault.local.db

import androidx.room.Dao
import androidx.room.Query
import vault.local.ExitCandidate

// The first entry of a Tenancy is the one an exit is compared with, so it is
// the only one that can make the Tenancy eligible.
private const val ELIGIBLE_ENTRIES =
    "SELECT e.tenancyId AS tenancyId, t.propertyId AS propertyId, " +
        "CASE WHEN TRIM(p.nickname) <> '' THEN p.nickname ELSE p.address END AS propertyLabel, " +
        "e.id AS entryInspectionId, e.sealedAtDevice AS entrySealedAtDevice " +
        "FROM inspections e JOIN tenancies t ON t.id = e.tenancyId JOIN properties p ON p.id = t.propertyId " +
        "WHERE e.kind = 'entry' AND e.status = 'SEALED' AND p.archived = 0 " +
        "AND NOT EXISTS (SELECT 1 FROM inspections x WHERE x.tenancyId = e.tenancyId AND x.kind = 'exit') " +
        "AND NOT EXISTS (SELECT 1 FROM inspections f WHERE f.tenancyId = e.tenancyId AND f.kind = 'entry' " +
        "AND (f.createdAtDevice < e.createdAtDevice OR (f.createdAtDevice = e.createdAtDevice AND f.rowid < e.rowid)))"

private const val NEWEST_FIRST = " ORDER BY e.sealedAtDevice DESC, e.id DESC"

@Dao
interface ExitCandidateDao {
    @Query("$ELIGIBLE_ENTRIES$NEWEST_FIRST LIMIT :limit")
    suspend fun list(limit: Int): List<ExitCandidate>

    @Query("$ELIGIBLE_ENTRIES AND t.propertyId = :propertyId$NEWEST_FIRST")
    suspend fun listForProperty(propertyId: String): List<ExitCandidate>
}
