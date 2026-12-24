package vault.ui.property

import vault.local.KIND_EXIT
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.db.LocalProperty
import vault.local.db.PropertyEligibility

// Everything one Property page shows, read together so its parts agree.
internal class PropertyDetails(
    val property: LocalProperty,
    val timeline: PropertyTimeline,
    val removal: PropertyEligibility,
)

internal suspend fun loadPropertyDetails(session: LocalSession, propertyId: String): PropertyDetails {
    val property = session.repository.getProperty(propertyId)
    val removal = session.propertyRemoval.eligibility(propertyId)
    if (property == null || removal == null) throw LocalValidationException("property not found")
    val cards = session.cards.forProperty(propertyId)
    val linked = cards.map { it.inspection }.filter { it.kind == KIND_EXIT && session.compare.hasLinkedEntry(it.id) }
    return PropertyDetails(property, propertyTimeline(cards, linked.mapTo(HashSet()) { it.id }), removal)
}
