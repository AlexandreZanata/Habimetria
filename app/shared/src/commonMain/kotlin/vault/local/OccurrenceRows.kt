package vault.local

import vault.local.db.VaultDatabase

// path is the stored original; views draw it through DerivativeStore
// with the same id, like any other photo.
data class OccurrencePhoto(
    val id: String,
    val path: String,
    val capturedAtDevice: String,
    val note: String?,
)

data class OccurrenceRow(
    val id: String,
    val propertyId: String,
    val title: String,
    val body: String?,
    val createdAtDevice: String,
    val attachments: List<OccurrencePhoto>,
)

// Read model for the problems noticed after an Inspection, newest first.
// An Occurrence belongs to the Property and stores no Inspection link.
class OccurrenceRowRepository(
    private val db: VaultDatabase,
    private val originals: OriginalStore,
) {
    suspend fun forProperty(propertyId: String): List<OccurrenceRow> {
        val occurrences = db.occurrenceRowDao().occurrences(propertyId)
        if (occurrences.isEmpty()) return emptyList()
        val photos = db.occurrenceRowDao().attachments(propertyId).groupBy { it.occurrenceId }
        return occurrences.map { occurrence ->
            OccurrenceRow(
                id = occurrence.id, propertyId = occurrence.propertyId,
                title = occurrence.title, body = occurrence.body,
                createdAtDevice = occurrence.createdAtDevice,
                attachments = photos[occurrence.id].orEmpty().map {
                    OccurrencePhoto(it.id, originals.originalPath(it.id), it.capturedAtDevice, it.note)
                },
            )
        }
    }

    // Everything recorded for the Property behind this Inspection, not a
    // subset tied to it: the data has no such link.
    suspend fun forInspection(inspectionId: String): List<OccurrenceRow> =
        forProperty(LocalOccurrenceRepository(db).propertyForInspection(inspectionId))
}
