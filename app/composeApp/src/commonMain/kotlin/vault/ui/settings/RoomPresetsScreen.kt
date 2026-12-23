package vault.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.components.rememberLoadingVisible
import vault.ui.shell.LocalMessenger
import vault.ui.start.RoomNameSheet

// The Room names offered when an Inspection starts. What is shown is what
// will be offered, including the built-in list while nothing was changed.
@Composable
fun RoomPresetsScreen(container: AppContainer) {
    val presets = container.session.roomPresets
    val data = rememberLoader { presets.suggestionList() }
    val value = data.value
    if (value == null) {
        val loading = rememberLoadingVisible(data.error == null)
        ScrollScreen {
            ErrorNotice(data.error, onRetry = data::reload)
            if (loading) RowsSkeleton()
        }
        return
    }
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    var adding by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var restoring by rememberSaveable { mutableStateOf(false) }
    // An edit starts from the list on screen: until the changed one arrives,
    // removing the next name would bring the first one back.
    val showChange: suspend () -> Unit = {
        data.reload()
        snapshotFlow { data.value !== value || data.error != null }.first { it }
    }

    ScrollScreen(footer = { PrimaryButton(SettingsStrings.addRoom, { adding = true }, icon = Icons.Filled.Add) }) {
        ErrorNotice(data.error, onRetry = data::reload)
        SupportingText(SettingsStrings.roomsBody)
        RowsCard {
            value.names.forEachIndexed { index, name ->
                if (index > 0) RowDivider()
                RoomRow(
                    name, enabled = !action.busy, removable = value.names.size > 1,
                    onRename = { renaming = name },
                    onRemove = {
                        action.run {
                            withContext(Dispatchers.Default) { presets.removeSuggestion(value, name) }
                            showChange()
                            messenger.showRemoved(
                                container, SettingsStrings.roomRemoved(name),
                                undo = { presets.putBackSuggestion(value, name) }, onUndone = data::reload,
                            )
                        }
                    },
                )
            }
        }
        if (value.names.size == 1) SupportingText(SettingsStrings.lastRoom)
        if (!restoring) ErrorNotice(action.error)
        if (value.changed) SecondaryButton(SettingsStrings.originalRooms, { restoring = true }, enabled = !action.busy)
    }

    if (adding) {
        RoomNameSheet(
            SettingsStrings.addRoom, initial = "", confirmLabel = Strings.add, existing = value.names,
            onConfirm = {
                withContext(Dispatchers.Default) { presets.addSuggestion(value, it) }
                data.reload()
            },
            onDismiss = { adding = false },
        )
    }
    renaming?.takeIf { it in value.names }?.let { name ->
        RoomNameSheet(
            SettingsStrings.renameRoom, initial = name, confirmLabel = Strings.save, existing = value.names,
            onConfirm = {
                withContext(Dispatchers.Default) { presets.renameSuggestion(value, name, it) }
                data.reload()
            },
            onDismiss = { renaming = null },
        )
    }
    if (restoring) {
        ConfirmDialog(
            title = SettingsStrings.originalRoomsTitle,
            confirmLabel = SettingsStrings.useOriginalRooms,
            destructive = true,
            busy = action.busy,
            onDismiss = { restoring = false },
            onConfirm = {
                action.run {
                    withContext(Dispatchers.Default) { presets.restoreOriginalSuggestions() }
                    showChange()
                    restoring = false
                    messenger.show(SettingsStrings.originalRoomsDone)
                }
            },
        ) {
            BodyText(SettingsStrings.originalRoomsBody)
            ErrorNotice(action.error)
        }
    }
}

@Composable
private fun RoomRow(name: String, enabled: Boolean, removable: Boolean, onRename: () -> Unit, onRemove: () -> Unit) {
    ActionRow(name, onClick = null, trailing = {
        Row {
            IconButton(onRename, enabled = enabled) { Icon(Icons.Outlined.Edit, SettingsStrings.editRoom(name)) }
            IconButton(onRemove, enabled = enabled && removable) {
                Icon(Icons.Outlined.DeleteOutline, SettingsStrings.removeRoom(name))
            }
        }
    })
}
