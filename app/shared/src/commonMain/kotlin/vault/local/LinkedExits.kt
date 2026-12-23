package vault.local

import vault.local.db.LocalInspection
import vault.local.db.LocalRoom
import vault.local.db.VaultDatabase

internal data class LinkedExitDraft(
    val entry: LocalInspection,
    val inspection: LocalInspection,
    val rooms: List<LocalRoom>,
)

// Rows of an exit that mirrors a sealed entry: same labels, order and N/A
// with fresh ids, linked by sourceRoomId for side-by-side pairing. Reads
// only; the caller holds localWrite and commits the rows in one transaction.
internal class LinkedExits(private val db: VaultDatabase) {
    suspend fun existing(tenancyId: String): LocalInspection? =
        db.inspectionDao().listForTenancy(tenancyId).firstOrNull { it.kind == KIND_EXIT }

    suspend fun draftFor(tenancyId: String): LinkedExitDraft {
        val tenancy = db.tenancyDao().get(tenancyId) ?: throw LocalValidationException("tenancy not found")
        val entry = db.inspectionDao().listForTenancy(tenancyId).firstOrNull { it.kind == KIND_ENTRY }
            ?: throw LocalValidationException("sealed entry required first")
        if (entry.status != STATUS_SEALED) throw LocalValidationException("entry must be sealed first")
        if (existing(tenancyId) != null) throw LocalValidationException("exit already exists")
        val property = activeProperty(db, tenancy.propertyId)
        val exit = LocalInspection(newLocalId("ins"), tenancyId, KIND_EXIT, STATUS_DRAFT, deviceNowIso(), null, property.id)
        val rooms = db.roomDao().listForInspection(entry.id).map { source ->
            draftRoom(exit.id, source.label, source.sort)
                .copy(naCategories = source.naCategories, sourceRoomId = source.id)
        }
        return LinkedExitDraft(entry, exit, rooms)
    }
}
