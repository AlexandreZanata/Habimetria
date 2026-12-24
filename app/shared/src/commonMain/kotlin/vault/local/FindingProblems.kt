package vault.local

import vault.findings.AppLocale
import vault.findings.FindingPreset
import vault.findings.label
import vault.local.db.LocalFindingProblem
import vault.local.db.VaultDatabase

const val MAX_PROBLEM_LABEL = 40

// User-customizable finding problems. Built-ins seed lazily with stable
// enum-name codes and pt-BR labels; customs carry "custom:<id>" codes.
// Findings keep storing codes, so sealed bytes stay stable while labels
// and availability evolve. At least one problem stays active.
data class ProblemOption(
    val code: String,
    val label: String,
    val active: Boolean,
    val builtin: Boolean,
)

// HIDDEN keeps the name for records that already use the type and only
// takes it out of new choices.
enum class ProblemRemoval { DELETED, HIDDEN }

class FindingProblemRepository(private val db: VaultDatabase) {
    suspend fun ensureSeeded() {
        val dao = db.findingProblemDao()
        for (preset in FindingPreset.entries) {
            dao.insert(
                LocalFindingProblem(
                    code = preset.name,
                    label = preset.label(AppLocale.PT),
                    active = true,
                    builtin = true,
                ),
            )
        }
    }

    suspend fun listAll(): List<ProblemOption> {
        ensureSeeded()
        return db.findingProblemDao().listAll().inChoiceOrder()
    }

    suspend fun listActive(): List<ProblemOption> {
        ensureSeeded()
        return db.findingProblemDao().listActive().inChoiceOrder()
    }

    // Check and write share the lock: two types hidden at the same moment
    // must not leave none active.
    suspend fun setActive(code: String, active: Boolean) {
        ensureSeeded()
        localWrite {
            if (!active && db.findingProblemDao().countOtherActive(code) == 0) {
                throw LocalValidationException("at least one problem stays active")
            }
            if (db.findingProblemDao().setActive(code, active) == 0) {
                throw LocalValidationException("problem not found")
            }
        }
    }

    suspend fun addCustom(label: String): ProblemOption {
        ensureSeeded()
        val clean = label.trim().take(MAX_PROBLEM_LABEL)
        if (clean.isEmpty()) throw LocalValidationException("problem label required")
        val row = LocalFindingProblem(
            code = "custom:${newLocalId("prob")}",
            label = clean,
            active = true,
            builtin = false,
        )
        db.findingProblemDao().insert(row)
        return row.toOption()
    }

    // Any use, draft or sealed, turns the deletion into hiding. Runs under
    // the write lock because addFindingWithCode checks and inserts there.
    suspend fun deleteCustom(code: String): ProblemRemoval {
        ensureSeeded()
        return localWrite { db.findingProblemDao().removeCustom(code) }
    }

    suspend fun resolveCode(code: String): ProblemOption? {
        ensureSeeded()
        return db.findingProblemDao().get(code)?.toOption()
    }

    // "Outro" closes the list: it is what is left when nothing else fits.
    private fun List<LocalFindingProblem>.inChoiceOrder(): List<ProblemOption> =
        sortedBy { it.code == FindingPreset.OTHER.name }.map { it.toOption() }

    private fun LocalFindingProblem.toOption() =
        ProblemOption(code = code, label = label, active = active, builtin = builtin)
}
