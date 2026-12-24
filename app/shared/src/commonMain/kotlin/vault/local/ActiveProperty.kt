package vault.local

import vault.local.db.LocalProperty
import vault.local.db.VaultDatabase

// New Inspections require an active Property (U09): restore an archived
// Property first. Resuming an existing draft never passes here.
internal suspend fun activeProperty(db: VaultDatabase, propertyId: String): LocalProperty {
    val property = db.propertyDao().get(propertyId) ?: throw LocalValidationException("property not found")
    if (property.archived) throw LocalValidationException("property archived")
    return property
}
