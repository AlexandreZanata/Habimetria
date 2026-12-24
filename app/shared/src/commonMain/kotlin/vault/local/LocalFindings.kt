package vault.local

import vault.findings.FindingPreset
import vault.local.db.LocalFinding
import vault.local.db.VaultDatabase

interface FindingOperations {
    suspend fun addFinding(
        roomId: String,
        evidenceId: String,
        preset: FindingPreset,
        note: String? = null,
    ): LocalFinding

    suspend fun addFindingWithCode(
        roomId: String,
        evidenceId: String,
        code: String,
        note: String? = null,
    ): LocalFinding

    // DRAFT-only. Changes the problem type and note; the photo stays.
    suspend fun updateFinding(findingId: String, code: String, note: String?): LocalFinding

    // DRAFT-only. Removes the Finding and never its photo. A Finding that
    // is already gone is a no-op, so a double tap is harmless.
    suspend fun deleteFinding(findingId: String)

    suspend fun findingsForRoom(roomId: String): List<LocalFinding>

    suspend fun findingsForEvidence(evidenceId: String): List<LocalFinding>
}

internal class LocalFindings(private val db: VaultDatabase) : FindingOperations {
    private val guard = LocalWriteGuard(db)

    override suspend fun addFinding(
        roomId: String,
        evidenceId: String,
        preset: FindingPreset,
        note: String?,
    ): LocalFinding = localWrite { insertFinding(roomId, evidenceId, preset.name, note) }

    // Code-based finding for customized problems: stores the stable code
    // (enum name or custom id). Unknown or inactive codes are rejected.
    // Checked under the write lock, so a problem type cannot be deleted
    // between this check and the insert.
    override suspend fun addFindingWithCode(
        roomId: String,
        evidenceId: String,
        code: String,
        note: String?,
    ): LocalFinding = localWrite {
        requireActiveProblem(code)
        insertFinding(roomId, evidenceId, code, note)
    }

    override suspend fun updateFinding(findingId: String, code: String, note: String?): LocalFinding = localWrite {
        val finding = db.findingDao().get(findingId)
            ?: throw LocalValidationException("finding not found")
        requireDraftRoom(finding)
        // A type hidden after it was used still allows editing the note.
        if (code != finding.preset) requireActiveProblem(code)
        val updated = finding.copy(preset = code, note = cleanNote(note))
        db.findingDao().update(updated)
        return@localWrite updated
    }

    override suspend fun deleteFinding(findingId: String) = localWrite {
        val finding = db.findingDao().get(findingId) ?: return@localWrite
        requireDraftRoom(finding)
        db.findingDao().delete(findingId)
    }

    override suspend fun findingsForRoom(roomId: String): List<LocalFinding> =
        db.findingDao().listForRoom(roomId)

    override suspend fun findingsForEvidence(evidenceId: String): List<LocalFinding> =
        db.findingDao().listForEvidence(evidenceId)

    private suspend fun insertFinding(
        roomId: String,
        evidenceId: String,
        presetCode: String,
        note: String?,
    ): LocalFinding {
        val room = guard.requireRoom(roomId)
        guard.requireDraft(room.inspectionId)
        val evidence = db.evidenceDao().get(evidenceId)
            ?: throw LocalValidationException("evidence not found")
        if (evidence.inspectionId != room.inspectionId || evidence.roomId != roomId) {
            throw LocalValidationException("evidence belongs to another inspection")
        }
        val row = LocalFinding(
            id = newLocalId("find"), roomId = roomId, evidenceId = evidenceId,
            preset = presetCode, note = cleanNote(note),
        )
        db.findingDao().insert(row)
        return row
    }

    private suspend fun requireDraftRoom(finding: LocalFinding) {
        guard.requireDraft(guard.requireRoom(finding.roomId).inspectionId)
    }

    private suspend fun requireActiveProblem(code: String) {
        val option = FindingProblemRepository(db).resolveCode(code)
            ?: throw LocalValidationException("unknown problem")
        if (!option.active) throw LocalValidationException("problem not active")
    }

    private fun cleanNote(note: String?): String? = note?.takeIf { it.isNotBlank() }
}
