package vault.local

import vault.local.db.VaultDatabase

// One row per Tenancy whose entry is SEALED and has no exit yet. Eligibility
// belongs to the Tenancy: one Property may hold several entry/exit pairs.
data class ExitCandidate(
    val tenancyId: String,
    val propertyId: String,
    // Nickname or address, as in the other listings.
    val propertyLabel: String,
    val entryInspectionId: String,
    val entrySealedAtDevice: String?,
)

class ExitCandidates(private val db: VaultDatabase) {
    // Latest sealed entry first. Without a limit nothing is left out: the
    // next exit usually belongs to one of the oldest entries.
    suspend fun list(limit: Int = Int.MAX_VALUE): List<ExitCandidate> = db.exitCandidateDao().list(limit.coerceAtLeast(1))

    suspend fun forProperty(propertyId: String): List<ExitCandidate> = db.exitCandidateDao().listForProperty(propertyId)
}
