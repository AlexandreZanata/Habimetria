package vault.nav

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// The navigation stack, owned by the application process and used from
// the main thread. Back always goes up one level: moving inside the
// journey replaces entries instead of stacking them, so history never
// replays. A route appears at most once, which also makes it a stable
// key for the saved state of its screen.
class VaultNavigator(initial: List<Route> = listOf(Route.Home)) {
    private val _stack = MutableStateFlow(initial.ifEmpty { listOf(Route.Home) })
    val stack: StateFlow<List<Route>> = _stack.asStateFlow()
    private val backHandlers = ArrayDeque<BackHandler>()
    private val _canGoBack = MutableStateFlow(_stack.value.size > 1)

    // Observed by the platform so the system Back gesture leaves the app
    // only when there is nothing to go back to.
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    val current: Route get() = _stack.value.last()

    fun navigate(route: Route) {
        val now = _stack.value
        when (route) {
            is Route.Rooms -> show(base(now) + route)
            is Route.Room -> show(base(now) + Route.Rooms(route.inspectionId) + route)
            is Route.Review -> show(base(now) + Route.Rooms(route.inspectionId) + route)
            is Route.Concluded -> show(base(now) + route)
            Route.Home, Route.Properties, Route.Settings -> selectDestination(route)
            else -> {
                val at = now.indexOf(route)
                show(if (at >= 0) now.take(at + 1) else now + route)
            }
        }
    }

    // Tabs never grow the stack. Selecting the current tab returns to its
    // root; Back from another tab returns to the home list.
    fun selectDestination(route: Route) {
        require(route.isDestinationRoot()) { "selectDestination needs a destination root" }
        show(listOf(Route.Home, route).distinct())
    }

    fun restore(trail: List<Route>) = show(trail.ifEmpty { listOf(Route.Home) })

    // Returns false when the app itself should close.
    fun back(): Boolean {
        val handler = backHandlers.lastOrNull()
        if (handler != null && handler.onBack()) return true
        return up()
    }

    // Leaves the current screen without asking its handler, for the
    // screen's own "leave" decision and for the journey exit action.
    fun up(): Boolean {
        val now = _stack.value
        if (now.size <= 1) return false
        show(now.dropLast(1))
        return true
    }

    // Leaves the whole journey at once; captures are already durable.
    fun leaveJourney() = show(base(_stack.value))

    // A removed target must not stay reachable through Back.
    fun forgetInspection(inspectionId: String) =
        show(_stack.value.filterNot { it.inspectionIdOrNull() == inspectionId })

    fun forgetProperty(propertyId: String) = show(
        _stack.value.filterNot {
            (it as? Route.PropertyDetail)?.propertyId == propertyId ||
                (it as? Route.Occurrences)?.propertyId == propertyId
        },
    )

    // A screen with inner steps handles Back first while it is visible.
    fun handleBack(onBack: () -> Boolean): BackHandler {
        val handler = BackHandler(onBack)
        backHandlers.addLast(handler)
        publishBack()
        return handler
    }

    inner class BackHandler internal constructor(internal val onBack: () -> Boolean) {
        fun remove() {
            backHandlers.remove(this)
            publishBack()
        }
    }

    // Lists and Property pages survive a journey; everything else opened
    // on the way is dropped when an inspection step or result opens.
    private fun base(stack: List<Route>): List<Route> = stack
        .takeWhile { it.isDestinationRoot() || it is Route.PropertyDetail }
        .ifEmpty { listOf(Route.Home) }

    private fun show(next: List<Route>) {
        _stack.value = next.ifEmpty { listOf(Route.Home) }
        publishBack()
    }

    private fun publishBack() {
        _canGoBack.value = _stack.value.size > 1 || backHandlers.isNotEmpty()
    }
}

// Destination that owns the visible screen, for the bar and rail.
fun List<Route>.destination(): Route = lastOrNull { it.isDestinationRoot() } ?: Route.Home
