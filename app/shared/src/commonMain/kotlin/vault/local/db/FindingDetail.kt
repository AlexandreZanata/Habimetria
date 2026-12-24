package vault.local.db

// One Finding joined with its Room, photo and current problem name.
// currentLabel is null when the problem type no longer exists here.
data class FindingDetail(
    val findingId: String,
    val roomId: String,
    val roomLabel: String,
    val evidenceId: String,
    val evidenceSequence: Int,
    val code: String,
    val currentLabel: String?,
    val note: String?,
)
