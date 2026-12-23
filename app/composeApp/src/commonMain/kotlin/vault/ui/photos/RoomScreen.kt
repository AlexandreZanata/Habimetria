package vault.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.rememberLoader
import vault.ui.start.InspectionEdits

// One Room: the five suggested shots, what was found in it, and one
// button for the next photo. Keyed by Room, so moving to the next one
// starts clean.
@Composable
fun RoomScreen(container: AppContainer, inspectionId: String, roomId: String, label: String) = key(roomId) {
    val filed by container.capture.filed.collectAsState()
    // A photo just filed, or a change made in the step 1 sheet.
    val data = rememberLoader(inspectionId, roomId, refresh = filed to InspectionEdits.revision) {
        container.session.roomData(inspectionId, roomId)
    }
    val value = data.value
    LaunchedEffect(value?.sealed) {
        if (value?.sealed == true) container.navigator.navigate(Route.Concluded(inspectionId))
    }
    when {
        value == null -> RoomsLoading(data)
        !value.sealed -> RoomContent(container, value, data.error, data::reload)
    }
}
