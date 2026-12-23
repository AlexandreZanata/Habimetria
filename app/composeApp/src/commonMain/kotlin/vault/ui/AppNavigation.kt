package vault.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import vault.local.JourneyStep
import vault.nav.Route
import vault.nav.destination
import vault.nav.inJourney
import vault.ui.shell.LocalMessenger
import vault.ui.shell.ShellActions
import vault.ui.shell.ShellChrome
import vault.ui.shell.VaultShell
import vault.ui.start.InspectionSetupSheet

private val roots = listOf(Route.Home, Route.Properties, Route.Settings)

// One shell around the visible route. Every entry of the stack keeps its
// own saved state, so lists stay where they were and forms keep their
// text when another screen opens above them.
@Composable
internal fun AppNavigation(container: AppContainer, dark: Boolean) {
    val navigator = container.navigator
    val stack by navigator.stack.collectAsState()
    val route = stack.last()
    val holder = rememberSaveableStateHolder()
    var known by rememberSaveable { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(stack) {
        val alive = (roots + stack).map(Route::toString).distinct()
        (known - alive.toSet()).forEach(holder::removeState)
        known = alive
    }
    var setupFor by rememberSaveable { mutableStateOf<String?>(null) }
    val messenger = LocalMessenger.current
    LaunchedEffect(Unit) { container.startup.takeRecovered()?.let(messenger::show) }

    VaultShell(
        chrome = ShellChrome(
            title = title(container, route),
            destination = stack.destination(),
            canGoBack = route !in roots,
            step = route.step(),
            showLeave = route.inJourney() && route !is Route.NewInspection,
        ),
        actions = ShellActions(
            onBack = { navigator.back() },
            onSelect = navigator::selectDestination,
            onStep = { step ->
                val inspectionId = route.draftId()
                if (inspectionId != null && step == JourneyStep.PROPERTY) setupFor = inspectionId
                if (inspectionId != null && step == JourneyStep.PHOTOS) navigator.navigate(Route.Rooms(inspectionId))
            },
            onLeave = navigator::leaveJourney,
        ),
        messages = messenger.host,
        dark = dark,
    ) {
        holder.SaveableStateProvider(route.toString()) { RouteContent(container, route) }
    }
    setupFor?.let { InspectionSetupSheet(container, it, onDismiss = { setupFor = null }) }
}

private fun Route.step(): JourneyStep? = when (this) {
    is Route.NewInspection -> JourneyStep.PROPERTY
    is Route.Rooms, is Route.Room -> JourneyStep.PHOTOS
    is Route.Review, is Route.ReportData -> JourneyStep.REVIEW
    else -> null
}

private fun Route.draftId(): String? = when (this) {
    is Route.Rooms -> inspectionId
    is Route.Room -> inspectionId
    is Route.Review -> inspectionId
    is Route.ReportData -> inspectionId
    else -> null
}

// Inside a journey the header says which Property this is; elsewhere it
// names the screen.
@Composable
private fun title(container: AppContainer, route: Route): String {
    val inspectionId = route.draftId() ?: return routeTitle(route)
    val label by produceState("", inspectionId) {
        value = try {
            container.session.cards.card(inspectionId)?.propertyLabel.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Strings.newInspection
        }
    }
    return label
}
