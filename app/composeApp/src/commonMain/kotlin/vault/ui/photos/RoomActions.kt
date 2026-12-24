package vault.ui.photos

import vault.local.CompareTag
import vault.local.FindingRow
import vault.local.ShotCategory
import vault.local.db.LocalEvidence

// What the pieces of the Room screen can ask for. A null shot is the
// photo of a problem.
internal class RoomActions(
    val photograph: (ShotCategory?) -> Unit,
    val setApplicable: (ShotCategory, Boolean) -> Unit,
    val answerChange: (ShotCategory, CompareTag?) -> Unit,
    val undoPhoto: (LocalEvidence) -> Unit,
    val openPhoto: (String) -> Unit,
    val openEntryPhoto: (ShotCategory) -> Unit,
    val registerProblem: (String) -> Unit,
    val editProblem: (FindingRow) -> Unit,
)
