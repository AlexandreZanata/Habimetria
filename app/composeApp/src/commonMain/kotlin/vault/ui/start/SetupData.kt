package vault.ui.start

import vault.local.KIND_ENTRY
import vault.local.KIND_TECHNICAL
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.RoomProgress
import vault.local.db.LocalProperty

// What the setup sheet shows about one DRAFT.
internal class SetupData(
    val kind: String,
    val propertyLabel: String,
    val property: LocalProperty?,
    val rooms: List<RoomProgress>,
    hasLinkedExit: Boolean,
) {
    // The kind it may become, or null when it has to stay.
    val kindTarget: String? = kindTarget(kind, hasLinkedExit)
}

internal fun kindTarget(kind: String, hasLinkedExit: Boolean): String? = when {
    hasLinkedExit -> null
    kind == KIND_ENTRY -> KIND_TECHNICAL
    kind == KIND_TECHNICAL -> KIND_ENTRY
    else -> null
}

internal suspend fun readSetupData(session: LocalSession, inspectionId: String): SetupData {
    val snapshot = session.journey.snapshot(inspectionId) ?: throw LocalValidationException("inspection not found")
    return SetupData(
        kind = snapshot.inspection.kind,
        propertyLabel = snapshot.propertyLabel,
        property = snapshot.propertyId?.let { session.repository.getProperty(it) },
        rooms = snapshot.rooms,
        hasLinkedExit = session.cards.card(inspectionId)?.hasLinkedExit == true,
    )
}
