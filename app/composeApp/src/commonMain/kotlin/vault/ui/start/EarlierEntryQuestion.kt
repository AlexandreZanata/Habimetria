package vault.ui.start

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import vault.local.ExitCandidate
import vault.local.KIND_EXIT
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.local.db.LocalProperty
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen

// The chosen Property has a concluded entry waiting for its exit: most
// people who come back to it want that exit, not a second entry.
@Composable
internal fun EarlierEntryQuestion(
    property: LocalProperty?,
    entries: List<ExitCandidate>,
    kind: String?,
    onRegisterExit: (ExitCandidate) -> Unit,
    onKeepSeparate: () -> Unit,
) = ScrollScreen {
    val offset = remember { deviceUtcOffsetMinutes() }
    val single = entries.singleOrNull()
    ScreenHeading(
        StartStrings.earlierTitle,
        if (single == null) StartStrings.earlierSeveral else StartStrings.earlierBody(formatDeviceDate(single.entrySealedAtDevice, offset)),
    )
    if (property != null) PropertyInQuestion(property.displayName, property.addressBelowName)
    entries.forEach { entry ->
        ChoiceCard(
            title = StartStrings.registerExit(if (single == null) formatDeviceDate(entry.entrySealedAtDevice, offset) else null),
            icon = Icons.AutoMirrored.Outlined.Logout,
            onClick = { onRegisterExit(entry) },
            supporting = StartStrings.registerExitBody,
        )
    }
    val standalone = kind == KIND_EXIT
    ChoiceCard(
        title = if (standalone) StartStrings.withoutComparison else StartStrings.newEntry,
        icon = if (standalone) Icons.AutoMirrored.Outlined.Logout else Icons.AutoMirrored.Outlined.Login,
        onClick = onKeepSeparate,
        supporting = if (standalone) StartStrings.withoutComparisonBody else StartStrings.newEntryBody,
    )
}
