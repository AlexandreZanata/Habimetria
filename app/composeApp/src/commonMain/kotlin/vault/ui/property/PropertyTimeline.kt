package vault.ui.property

import vault.local.InspectionCard
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.local.STATUS_DRAFT
import vault.local.STATUS_SEALED

// One Tenancy as the user knows it: a rental with an entry and an exit.
// Older data may hold two entries in one Tenancy; every Inspection stays
// listed, and only the first entry decides about the exit.
internal data class Rental(
    val id: String,
    val entries: List<InspectionCard>,
    val exits: List<InspectionCard>,
    // Exit that still has Rooms linked to the entry.
    val comparableExitId: String?,
) {
    val entry: InspectionCard? get() = entries.firstOrNull()

    val awaitsExit: Boolean
        get() = exits.isEmpty() && entry?.inspection?.run { status == STATUS_SEALED && tenancyId != null } == true

    internal val startedAt: String get() = (entries + exits).minOf { it.inspection.createdAtDevice }
}

internal data class PropertyTimeline(val rentals: List<Rental>, val technical: List<InspectionCard>) {
    val inspections: List<InspectionCard> get() = rentals.flatMap { it.entries + it.exits } + technical
}

// Newest rental first, by when it began: an exit done late for an old
// rental must not push the current one down. `linkedExits` holds the exits
// that can really be compared.
internal fun propertyTimeline(cards: List<InspectionCard>, linkedExits: Set<String> = emptySet()): PropertyTimeline {
    val (rental, technical) = cards.partition { it.inspection.kind in rentalKinds }
    val rentals = rental.groupBy { it.inspection.tenancyId ?: it.inspection.id }.map { (id, group) ->
        val oldestFirst = group.sortedBy { it.inspection.createdAtDevice }
        val exits = oldestFirst.filter { it.inspection.kind == KIND_EXIT }
        Rental(
            id = id,
            entries = oldestFirst.filter { it.inspection.kind == KIND_ENTRY },
            exits = exits,
            comparableExitId = exits.firstOrNull { it.inspection.id in linkedExits }?.inspection?.id,
        )
    }
    return PropertyTimeline(
        rentals = rentals.sortedByDescending { it.startedAt },
        technical = technical.sortedByDescending { it.inspection.createdAtDevice },
    )
}

internal sealed interface PropertyAction {
    data class Continue(val card: InspectionCard) : PropertyAction
    data class StartExit(val rental: Rental) : PropertyAction
    data object NewInspection : PropertyAction
    data object Restore : PropertyAction
}

// The single next step of the page. Something unfinished always wins, even
// when archived. Only the current rental asks for its exit: an older one
// that never had it does not hold back a new Inspection.
internal fun nextPropertyAction(timeline: PropertyTimeline, archived: Boolean): PropertyAction {
    val draft = timeline.inspections
        .filter { it.inspection.status == STATUS_DRAFT }
        .maxByOrNull { it.inspection.createdAtDevice }
    val current = timeline.rentals.firstOrNull()
    return when {
        draft != null -> PropertyAction.Continue(draft)
        archived -> PropertyAction.Restore
        current != null && current.awaitsExit -> PropertyAction.StartExit(current)
        else -> PropertyAction.NewInspection
    }
}
