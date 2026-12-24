package vault.local

import vault.findings.AppLocale
import vault.findings.FindingPreset
import vault.findings.label
import vault.local.db.FindingDetail
import vault.local.db.VaultDatabase

// Shown when a stored code has no name left on this device.
const val UNNAMED_PROBLEM_LABEL = "Problema"

data class FindingRow(
    val findingId: String,
    val roomId: String,
    val roomLabel: String,
    val evidenceId: String,
    val evidenceSequence: Int,
    val code: String,
    val label: String,
    val note: String?,
)

// Read model for the lists of problems. Rows come in the order the PDF
// numbers its observations, so row N on screen is OBS-N on paper.
class FindingRowRepository(private val db: VaultDatabase) {
    suspend fun findingRows(inspectionId: String): List<FindingRow> =
        labelled(inspectionId, db.findingDao().listDetails(inspectionId, roomId = null))

    suspend fun forRoom(roomId: String): List<FindingRow> {
        val inspectionId = db.roomDao().get(roomId)?.inspectionId ?: return emptyList()
        return labelled(inspectionId, db.findingDao().listDetails(inspectionId, roomId))
    }

    private suspend fun labelled(inspectionId: String, details: List<FindingDetail>): List<FindingRow> {
        if (details.isEmpty()) return emptyList()
        val frozen = frozenLabels(inspectionId)
        return details.map {
            FindingRow(
                findingId = it.findingId, roomId = it.roomId, roomLabel = it.roomLabel,
                evidenceId = it.evidenceId, evidenceSequence = it.evidenceSequence,
                code = it.code, label = displayLabel(it.code, frozen[it.code], it.currentLabel),
                note = it.note,
            )
        }
    }

    // Only a SEALED Inspection has a Manifest. Its names win over later
    // changes in Settings, so the screen repeats what the PDF prints.
    private suspend fun frozenLabels(inspectionId: String): Map<String, String> =
        db.manifestDao().getByInspection(inspectionId)?.let { manifestSnapshot(it).findingLabels }.orEmpty()

    // A seal made after the type was deleted froze the code as its own
    // name; that counts as no name, a raw code never reaches the screen.
    private fun displayLabel(code: String, frozen: String?, current: String?): String =
        listOf(frozen, current).firstOrNull { !it.isNullOrBlank() && it != code }
            ?: FindingPreset.entries.firstOrNull { it.name == code }?.label(AppLocale.PT)
            ?: UNNAMED_PROBLEM_LABEL
}
