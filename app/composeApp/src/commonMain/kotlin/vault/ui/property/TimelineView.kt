package vault.ui.property

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import vault.local.InspectionCard
import vault.local.KIND_ENTRY
import vault.local.KIND_EXIT
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.PanelCard
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText

internal class TimelineActions(
    val onOpen: (InspectionCard) -> Unit,
    val onDelete: (InspectionCard) -> Unit,
    val onExit: (Rental) -> Unit,
    val onCompare: (exitInspectionId: String) -> Unit,
)

// The history of the Property: each rental with entry, exit and
// comparison, then the technical Inspections.
@Composable
internal fun TimelineView(timeline: PropertyTimeline, archived: Boolean, actions: TimelineActions) {
    if (timeline.inspections.isEmpty()) PanelCard { SupportingText(TimelineStrings.empty) }
    timeline.rentals.forEach { rental ->
        val alone = timeline.rentals.size == 1
        SectionTitle(
            if (alone) {
                TimelineStrings.rental
            } else {
                TimelineStrings.rentalTitle(rental.entry?.concludedOn(), rental.exits.firstOrNull()?.concludedOn())
            },
        )
        RentalCard(rental, archived, actions)
    }
    if (timeline.technical.isNotEmpty()) {
        SectionTitle(TimelineStrings.technical)
        RowsCard {
            timeline.technical.forEachIndexed { index, card ->
                if (index > 0) RowDivider()
                InspectionEntry(Strings.kindTitle(card.inspection.kind), card, { actions.onOpen(card) }, { actions.onDelete(card) })
            }
        }
    }
}

@Composable
private fun RentalCard(rental: Rental, archived: Boolean, actions: TimelineActions) = RowsCard {
    if (rental.entries.isEmpty()) {
        ActionRow(Strings.kind(KIND_ENTRY), null, icon = Icons.Outlined.RadioButtonUnchecked, supporting = TimelineStrings.entryElsewhere)
    }
    (rental.entries + rental.exits).forEachIndexed { index, card ->
        if (index > 0 || rental.entries.isEmpty()) RowDivider()
        InspectionEntry(Strings.kind(card.inspection.kind), card, { actions.onOpen(card) }, { actions.onDelete(card) })
    }
    if (rental.exits.isEmpty()) {
        RowDivider()
        MissingExit(rental, archived, actions.onExit)
    }
    val comparable = rental.exits.firstOrNull { it.inspection.id == rental.comparableExitId } ?: return@RowsCard
    val ready = comparable.photoCount > 0
    RowDivider()
    ActionRow(
        TimelineStrings.comparison,
        onClick = if (ready) ({ actions.onCompare(comparable.inspection.id) }) else null,
        icon = Icons.Outlined.Compare,
        supporting = if (ready) TimelineStrings.comparisonReady else TimelineStrings.comparisonWaiting,
    )
}

@Composable
private fun MissingExit(rental: Rental, archived: Boolean, onExit: (Rental) -> Unit) {
    val available = rental.awaitsExit && !archived
    ActionRow(
        Strings.kind(KIND_EXIT),
        onClick = if (available) ({ onExit(rental) }) else null,
        icon = Icons.Outlined.RadioButtonUnchecked,
        supporting = when {
            available -> TimelineStrings.exitMissing
            rental.awaitsExit -> TimelineStrings.exitArchived
            else -> TimelineStrings.exitAfterEntry
        },
    )
}
