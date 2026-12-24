package vault.ui.property

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.db.PropertyArchiveOutcome
import vault.local.db.PropertyRestoreOutcome

// Archiving only hides the Property from the active list; repeating either
// call changes nothing.
internal suspend fun LocalSession.archiveProperty(propertyId: String) = withContext(Dispatchers.Default) {
    if (propertyRemoval.archive(propertyId) == PropertyArchiveOutcome.Missing) throw LocalValidationException("property not found")
}

internal suspend fun LocalSession.restoreProperty(propertyId: String) = withContext(Dispatchers.Default) {
    if (propertyRemoval.restore(propertyId) == PropertyRestoreOutcome.Missing) throw LocalValidationException("property not found")
}
