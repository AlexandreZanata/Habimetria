package vault.ui.start

import vault.local.ExitCandidate
import vault.local.InspectionCard
import vault.local.KIND_EXIT
import vault.local.LocalSession
import vault.local.STATUS_DRAFT
import vault.local.db.LocalProperty
import vault.local.roomSuggestions

// What the wizard reads once, before its first question, so that every
// answer leads to the next one without waiting.
internal class StartData(
    val known: LocalProperty?,
    val properties: List<LocalProperty>,
    val candidates: List<ExitCandidate>,
    // Exits already started: continuing one is never a new Inspection.
    val startedExits: List<InspectionCard>,
    val suggestions: List<String>,
) {
    val options = StartOptions(known?.id, properties.isNotEmpty(), candidates.map { it.propertyId }.toSet())

    fun property(id: String?): LocalProperty? = if (id == null) null else known?.takeIf { it.id == id } ?: properties.firstOrNull { it.id == id }
}

// An archived or removed Property cannot start anything: the question is
// asked instead, with the Properties that can.
internal suspend fun readStartData(session: LocalSession, propertyId: String?): StartData {
    val known = propertyId?.let { session.repository.getProperty(it) }?.takeUnless { it.archived }
    return StartData(
        known = known,
        properties = session.repository.listProperties().filterNot { it.archived },
        candidates = if (known == null) session.exitCandidates.list() else session.exitCandidates.forProperty(known.id),
        startedExits = startedExits(if (known == null) session.cards.cards(STATUS_DRAFT) else session.cards.forProperty(known.id)),
        suggestions = session.roomPresets.roomSuggestions(),
    )
}

internal fun startedExits(cards: List<InspectionCard>): List<InspectionCard> =
    cards.filter { it.inspection.kind == KIND_EXIT && it.inspection.status == STATUS_DRAFT }

internal val LocalProperty.displayName: String get() = nickname.trim().ifEmpty { address }

// Second line under a nickname; without one the address is the name.
internal val LocalProperty.addressBelowName: String? get() = address.takeIf { nickname.isNotBlank() }
