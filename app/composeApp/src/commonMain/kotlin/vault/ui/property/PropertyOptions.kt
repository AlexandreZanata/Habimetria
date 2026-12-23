package vault.ui.property

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.STATUS_SEALED
import vault.ui.AppContainer
import vault.ui.components.ActionRow
import vault.ui.components.ErrorNotice
import vault.ui.components.RowDivider
import vault.ui.components.RowsCard
import vault.ui.components.SectionTitle
import vault.ui.components.rememberActionRunner
import vault.ui.shell.LocalMessenger

private const val ARCHIVE = "archive"
private const val DELETE = "delete"

// Name and address, archive and delete. Deletion that is not possible
// stays visible with its reason instead of failing after a tap.
@Composable
internal fun PropertyOptions(
    container: AppContainer,
    details: PropertyDetails,
    onRestore: suspend () -> Unit,
    onChanged: () -> Unit,
) {
    val property = details.property
    val messenger = LocalMessenger.current
    val restoring = rememberActionRunner()
    var editing by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    val inspections = details.timeline.inspections
    val block = deletionBlock(details.removal, inspections.size)
    val unsaved = typed != null && typed != property.formTexts()

    SectionTitle(PropertyStrings.options)
    RowsCard {
        ActionRow(
            PropertyStrings.editData, { editing = true }, icon = Icons.Outlined.Edit,
            supporting = if (unsaved) PropertyStrings.unsaved else null, trailing = {},
        )
        RowDivider()
        if (property.archived) {
            ActionRow(
                PropertyStrings.restore, { restoring.run(onRestore) }, icon = Icons.Outlined.Unarchive,
                enabled = !restoring.busy, trailing = {},
            )
        } else {
            ActionRow(
                PropertyStrings.archive, { asking = ARCHIVE }, icon = Icons.Outlined.Archive,
                supporting = PropertyStrings.archiveSupporting, trailing = {},
            )
        }
        RowDivider()
        ActionRow(
            PropertyStrings.delete, if (block == null) ({ asking = DELETE }) else null, icon = Icons.Outlined.DeleteOutline,
            supporting = block, destructive = block == null,
        )
    }
    ErrorNotice(restoring.error)

    if (editing) {
        PropertyDataSheet(
            container, property,
            texts = typed ?: property.formTexts(),
            unsaved = unsaved,
            hasConcluded = inspections.any { it.inspection.status == STATUS_SEALED },
            onTyped = { typed = it },
            onSaved = {
                typed = null
                editing = false
                messenger.show(PropertyStrings.dataSaved)
                onChanged()
            },
            onDismiss = { editing = false },
        )
    }
    when (asking) {
        ARCHIVE -> ArchivePropertyDialog(container, property, onDismiss = { asking = null }, onArchived = onChanged)
        DELETE -> DeletePropertyDialog(container, property, onDismiss = { asking = null }, onRefused = onChanged)
    }
}
