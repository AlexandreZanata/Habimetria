package vault.nav

import vault.local.NavigationProgress

// Journey step codes stored in NavigationProgress.step.
internal object StepCodes {
    const val NEW = "new"
    const val REVIEW = "review"
    const val DATA = "data"
}

// Repository facts needed to validate a stored trail. Callers read these
// from the repositories; the mapping stays synchronous and testable.
data class RestoreFacts(
    val inspectionExists: Boolean,
    val inspectionSealed: Boolean,
    val roomExists: Boolean,
    val propertyExists: Boolean,
)

// What to store for the current stack: stable IDs only. Property and
// inspection are kept together so a journey opened from a Property page
// returns there after a restart.
fun progressOf(stack: List<Route>): NavigationProgress {
    val root = stack.lastOrNull { it.isDestinationRoot() } ?: Route.Home
    val room = stack.lastOrNull { it is Route.Room } as Route.Room?
    val top = stack.lastOrNull()
    return NavigationProgress(
        inspectionId = stack.asReversed().firstNotNullOfOrNull { it.inspectionIdOrNull() },
        roomId = room?.roomId,
        roomLabel = room?.label,
        destination = Destinations.codeFor(root),
        propertyId = (stack.lastOrNull { it is Route.PropertyDetail } as Route.PropertyDetail?)?.propertyId
            ?: (top as? Route.NewInspection)?.propertyId,
        step = when (top) {
            is Route.NewInspection -> StepCodes.NEW
            is Route.Review -> StepCodes.REVIEW
            is Route.ReportData -> StepCodes.DATA
            else -> ""
        },
    )
}

// Restart trail from stored progress, revalidated. Removed targets fall
// back to their list, SEALED never restores an editing route and stale
// rooms are dropped. keepWizard is true only when the platform also
// restores the typed answers; otherwise an empty form would open.
fun trailFor(
    progress: NavigationProgress,
    facts: RestoreFacts,
    keepWizard: Boolean = false,
): List<Route> {
    val inspectionId = progress.inspectionId?.takeIf { it.isNotBlank() }
    val propertyId = progress.propertyId?.takeIf { it.isNotBlank() }
    val validProperty = propertyId?.takeIf { facts.propertyExists }
    val wizard = keepWizard && progress.step == StepCodes.NEW
    // Files written before destination codes existed carry a blank one.
    val fromProperty = propertyId != null && (
        progress.destination == Destinations.PROPERTIES ||
            (progress.destination.isBlank() && inspectionId == null)
        )
    val base = when {
        fromProperty && validProperty != null ->
            listOf(Route.Home, Route.Properties, Route.PropertyDetail(validProperty))
        fromProperty -> listOf(Route.Home, Route.Properties)
        inspectionId != null && facts.inspectionExists -> listOf(Route.Home)
        else -> listOf(Route.Home, Destinations.rootFor(progress.destination)).distinct()
    }
    if (inspectionId == null || !facts.inspectionExists) {
        return if (wizard) base + Route.NewInspection(validProperty) else base
    }
    if (facts.inspectionSealed) return base + Route.Concluded(inspectionId)
    val photos = base + Route.Rooms(inspectionId)
    val roomId = progress.roomId?.takeIf { it.isNotBlank() }
    val label = progress.roomLabel?.takeIf { it.isNotBlank() }
    return when {
        progress.step == StepCodes.REVIEW -> photos + Route.Review(inspectionId)
        progress.step == StepCodes.DATA ->
            photos + Route.Review(inspectionId) + Route.ReportData(inspectionId)
        roomId != null && label != null && facts.roomExists ->
            photos + Route.Room(inspectionId, roomId, label)
        else -> photos
    }
}

internal fun Route.inspectionIdOrNull(): String? = when (this) {
    is Route.Rooms -> inspectionId
    is Route.Room -> inspectionId
    is Route.Review -> inspectionId
    is Route.ReportData -> inspectionId
    is Route.Concluded -> inspectionId
    is Route.ConcludedPhotos -> inspectionId
    is Route.Compare -> exitInspectionId
    is Route.VerifyReport -> inspectionId
    else -> null
}
