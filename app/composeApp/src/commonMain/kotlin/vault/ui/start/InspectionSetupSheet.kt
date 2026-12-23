package vault.ui.start

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.KIND_EXIT
import vault.local.db.LocalRoom
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ActionRow
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SkeletonCard
import vault.ui.components.SkeletonLine
import vault.ui.components.SupportingText
import vault.ui.components.VaultSheet
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.inspection.InspectionStrings
import vault.ui.photos.AddRoomSheet
import vault.ui.photos.RemoveRoomDialog
import vault.ui.photos.RenameRoomSheet

// Step 1 of an Inspection already started: which Property, which kind and
// which Rooms, with what can still be corrected while it is a DRAFT.
@Composable
fun InspectionSetupSheet(container: AppContainer, inspectionId: String, onDismiss: () -> Unit) {
    val data = rememberLoader(inspectionId) { readSetupData(container.session, inspectionId) }
    val action = rememberActionRunner()
    var kindTarget by rememberSaveable { mutableStateOf<String?>(null) }
    // Null is closed, blank names a new Room, otherwise the ID being renamed.
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val rooms = data.value?.rooms.orEmpty()
    val stored = {
        InspectionEdits.changed()
        data.reload()
    }
    val change: SetupChange = { write ->
        try {
            withContext(Dispatchers.Default) { write() }
        } finally {
            stored()
        }
    }

    // One sheet at a time: naming takes the place of the list and returns
    // to it. Until the Rooms are read there is nothing to name yet.
    val renamed = rooms.firstOrNull { it.room.id == naming }?.room
    if (renamed != null) {
        RenameRoomSheet(
            container, renamed, rooms,
            onDone = { name ->
                stored()
                if (container.isShowing(renamed)) container.navigator.navigate(Route.Room(inspectionId, renamed.id, name))
            },
            onDismiss = { naming = null },
        )
    } else if (naming == "" && data.value != null) {
        AddRoomSheet(container, inspectionId, rooms, onDone = stored, onDismiss = { naming = null })
    } else {
        VaultSheet(SetupStrings.title, onDismiss) {
            LoadedContent(data, skeleton = { SetupSkeleton() }) { setup ->
                PropertySection(container, setup, onDismiss)
                KindSection(setup, onChange = { kindTarget = it })
                SetupRooms(
                    rooms = setup.rooms,
                    action = action,
                    onAdd = { naming = "" },
                    onRename = { naming = it.room.id },
                    onMove = { row, index -> action.run { change { container.session.repository.moveRoom(row.room.id, index) } } },
                    onRemove = { removing = it.room.id },
                )
                SecondaryButton(Strings.close, onDismiss, Modifier.fillMaxWidth())
            }
        }
    }
    kindTarget?.let { target ->
        KindChangeDialog(container, inspectionId, target, change, onDismiss = { kindTarget = null })
    }
    rooms.firstOrNull { it.room.id == removing }?.let { row ->
        RemoveRoomDialog(
            container, row,
            onOpenRoom = {
                onDismiss()
                container.navigator.navigate(Route.Room(inspectionId, row.room.id, row.room.label))
            },
            onRemoved = {
                stored()
                if (container.isShowing(row.room)) container.navigator.navigate(Route.Rooms(inspectionId))
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun PropertySection(container: AppContainer, setup: SetupData, onDismiss: () -> Unit) = RowsCard {
    ActionRow(
        setup.propertyLabel.ifBlank { InspectionStrings.propertyRemoved },
        onClick = null, icon = Icons.Outlined.HomeWork, supporting = setup.property?.addressBelowName,
    )
    val propertyId = setup.property?.id
    if (propertyId != null) {
        RowDivider()
        ActionRow(SetupStrings.openProperty, icon = Icons.AutoMirrored.Outlined.OpenInNew, onClick = {
            onDismiss()
            container.navigator.navigate(Route.PropertyDetail(propertyId))
        })
    }
}

// Entry and technical correct each other; an exit keeps what it is.
@Composable
private fun KindSection(setup: SetupData, onChange: (String) -> Unit) {
    SectionTitle(SetupStrings.kindSection)
    RowsCard {
        ActionRow(
            Strings.kindTitle(setup.kind), onClick = null,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        val target = setup.kindTarget
        if (target != null) {
            RowDivider()
            ActionRow(SetupStrings.changeKind(target), { onChange(target) }, icon = Icons.Outlined.SwapHoriz)
        }
    }
    if (setup.kind == KIND_EXIT) SupportingText(SetupStrings.exitKeepsKind)
}

private fun AppContainer.isShowing(room: LocalRoom): Boolean = (navigator.current as? Route.Room)?.roomId == room.id

@Composable
private fun SetupSkeleton() = LoadingSkeleton {
    SkeletonCard { SkeletonLine(0.8f); SkeletonLine(0.5f) }
    SkeletonCard { SkeletonLine(0.5f); SkeletonLine(0.7f) }
    SkeletonCard { repeat(3) { SkeletonLine(0.6f) } }
}
