package vault.nav

// App routes. Navigation state lives here, never in screen-local memory,
// so process death and tests share one source of truth. The three roots
// are the global destinations; everything else is opened from them.
sealed interface Route {
    data object Home : Route
    data object Properties : Route
    data object Settings : Route

    // Inspection journey, in step order.
    data class NewInspection(val propertyId: String? = null) : Route
    data class Rooms(val inspectionId: String) : Route
    data class Room(val inspectionId: String, val roomId: String, val label: String) : Route
    data class Review(val inspectionId: String) : Route
    data class ReportData(val inspectionId: String, val field: String? = null) : Route

    // Result of a SEALED inspection and what can be opened from it.
    data class Concluded(val inspectionId: String) : Route
    data class ConcludedPhotos(val inspectionId: String) : Route
    data class Compare(val exitInspectionId: String) : Route
    data class VerifyReport(val inspectionId: String? = null) : Route

    data class PropertyDetail(val propertyId: String) : Route
    data class Occurrences(val propertyId: String, val inspectionId: String? = null) : Route

    data object MyData : Route
    data object RoomPresets : Route
    data object FindingProblems : Route
    data object GoogleDrive : Route
    data object Help : Route
    data object Privacy : Route
    data object About : Route
    data object Licenses : Route
    data object Account : Route
}

fun Route.isDestinationRoot(): Boolean = when (this) {
    Route.Home, Route.Properties, Route.Settings -> true
    else -> false
}

// Journey routes hide the destination bar and show the step header, so
// there is one way forward and one way out.
fun Route.inJourney(): Boolean = when (this) {
    is Route.NewInspection, is Route.Rooms, is Route.Room,
    is Route.Review, is Route.ReportData,
    -> true
    else -> false
}

// Persisted codes for NavigationProgress.destination. Unknown codes and
// the retired "inspections" and "reports" tabs open the home list.
object Destinations {
    const val HOME = "home"
    const val PROPERTIES = "properties"
    const val SETTINGS = "settings"

    fun rootFor(code: String): Route = when (code) {
        PROPERTIES -> Route.Properties
        SETTINGS -> Route.Settings
        else -> Route.Home
    }

    fun codeFor(route: Route): String = when (route) {
        Route.Properties -> PROPERTIES
        Route.Settings -> SETTINGS
        else -> HOME
    }
}
