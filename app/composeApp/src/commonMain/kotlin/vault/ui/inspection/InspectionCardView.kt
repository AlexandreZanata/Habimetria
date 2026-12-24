package vault.ui.inspection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vault.local.FinishState
import vault.local.InspectionCard
import vault.local.KIND_ENTRY
import vault.local.STATUS_SEALED
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BusyStatus
import vault.ui.components.ButtonPair
import vault.ui.components.ErrorNotice
import vault.ui.components.FilePhoto
import vault.ui.components.PanelCard
import vault.ui.components.PrimaryButton
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText
import vault.ui.components.rememberActionRunner
import vault.ui.property.CoverRevision

// One Inspection in a list: where, what, how far, and the single next
// thing to do. The whole card opens it. `onChanged` runs after removal.
@Composable
fun InspectionCardView(container: AppContainer, card: InspectionCard, onChanged: () -> Unit, modifier: Modifier = Modifier) {
    val inspection = card.inspection
    val sealed = inspection.status == STATUS_SEALED
    val offset = remember { deviceUtcOffsetMinutes() }
    val concludedOn = formatDeviceDate(inspection.sealedAtDevice, offset)
    val label = card.propertyLabel.ifBlank { InspectionStrings.propertyRemoved }
    var deleting by rememberSaveable(inspection.id) { mutableStateOf(false) }
    var startingExit by rememberSaveable(inspection.id) { mutableStateOf(false) }

    PanelCard(modifier, onClick = { container.navigator.openInspection(card) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            val propertyId = card.propertyId
            if (card.propertyPhotoPath != null && propertyId != null) {
                val revision by CoverRevision.value.collectAsState()
                FilePhoto(
                    // By ID, never the stored path: iOS moves the app folder.
                    container.session.propertyCovers.coverPath(propertyId), null,
                    Modifier.size(56.dp).clip(MaterialTheme.shapes.small), version = revision, maxEdge = 320,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                SupportingText(
                    InspectionStrings.kindAndDate(inspection.kind, concludedOn, formatDeviceDate(inspection.createdAtDevice, offset)),
                )
            }
            CardMenu(label) { deleting = true }
        }
        if (sealed) {
            ConcludedActions(container, card, onExit = { startingExit = true })
        } else {
            Text(InspectionStrings.progress(card), style = MaterialTheme.typography.bodyMedium)
            PrimaryButton(Strings.continueAction, { container.navigator.openInspection(card) })
        }
    }
    if (deleting) DeleteInspectionDialog(container, card, onDismiss = { deleting = false }, onDeleted = onChanged)
    val tenancyId = inspection.tenancyId
    if (startingExit && tenancyId != null) {
        StartExitDialog(container, tenancyId, concludedOn, onDismiss = { startingExit = false })
    }
}

@Composable
private fun ConcludedActions(container: AppContainer, card: InspectionCard, onExit: () -> Unit) {
    val id = card.inspection.id
    val finishing by container.finishing.state(id).collectAsState()
    val action = rememberActionRunner()
    val report = remember(container) { ReportHandOff(container.session, container.documents) }
    var problem by remember(id) { mutableStateOf<String?>(null) }
    val running = finishing as? FinishState.Running
    val exit: (@Composable () -> Unit)? = if (!card.awaitsExit) null else {
        { SecondaryButton(InspectionStrings.exitTitle, onExit, Modifier.semantics { contentDescription = Strings.startExit }) }
    }
    val main: (@Composable () -> Unit)? = when {
        running != null -> null
        card.readyReportId != null || finishing is FinishState.Ready -> {
            { SecondaryButton(Strings.sharePdf, { action.run { problem = report.share(id) } }, enabled = !action.busy) }
        }
        else -> {
            {
                PrimaryButton(Strings.generatePdf, {
                    container.finishing.generate(id)
                    container.navigator.navigate(Route.Concluded(id))
                })
            }
        }
    }
    if (running != null) {
        BusyStatus(
            InspectionStrings.generating,
            progress = if (running.pages > 0) running.page / running.pages.toFloat() else null,
        )
    }
    ErrorNotice(problem ?: action.error)
    if (main != null && exit != null) ButtonPair(exit, main) else (main ?: exit)?.invoke()
}

private val InspectionCard.awaitsExit: Boolean
    get() = inspection.kind == KIND_ENTRY && !hasLinkedExit && inspection.tenancyId != null && !propertyArchived

@Composable
private fun CardMenu(label: String, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Filled.MoreVert, InspectionStrings.options(label)) }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(InspectionStrings.deleteAction, color = MaterialTheme.colorScheme.error) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}
