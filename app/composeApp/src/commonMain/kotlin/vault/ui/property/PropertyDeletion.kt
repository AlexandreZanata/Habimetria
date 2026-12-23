package vault.ui.property

import vault.local.db.PropertyEligibility

// Why this Property cannot be deleted now, and what to do instead. Null
// when it can. What the user cannot remove is said first, so nobody
// deletes Inspections for nothing. Follows PropertyRemovalDao.
internal fun deletionBlock(removal: PropertyEligibility, inspections: Int): String? = when {
    removal.canDelete -> null
    removal.hasMirrorLink -> PropertyStrings.keptByAccount
    inspections > 0 || removal.occurrenceCount > 0 -> PropertyStrings.deleteFirst(inspections, removal.occurrenceCount)
    else -> PropertyStrings.keptByRental
}
