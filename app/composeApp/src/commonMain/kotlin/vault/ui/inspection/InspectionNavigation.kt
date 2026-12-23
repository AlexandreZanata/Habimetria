package vault.ui.inspection

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.InspectionCard
import vault.local.JourneyStep
import vault.local.STATUS_SEALED
import vault.nav.Route
import vault.nav.VaultNavigator
import vault.ui.AppContainer

// Opens an Inspection where it stands: the result page when SEALED,
// otherwise the step that still has something to do.
fun VaultNavigator.openInspection(card: InspectionCard) {
    val id = card.inspection.id
    navigate(
        when {
            card.inspection.status == STATUS_SEALED -> Route.Concluded(id)
            card.step == JourneyStep.REVIEW -> Route.Review(id)
            else -> Route.Rooms(id)
        },
    )
}

// Continues the exit of a rental or creates it with the entry's Rooms.
suspend fun AppContainer.openExit(tenancyId: String) {
    val exit = withContext(Dispatchers.Default) { session.starter.openOrStartExit(tenancyId) }
    navigator.navigate(Route.Rooms(exit.id))
}
