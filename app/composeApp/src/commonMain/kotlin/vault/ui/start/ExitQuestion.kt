package vault.ui.start

import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import vault.local.ExitCandidate
import vault.local.InspectionCard
import vault.local.deviceUtcOffsetMinutes
import vault.local.formatDeviceDate
import vault.ui.components.ListScreen
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.inspection.InspectionStrings

// Which entry this exit belongs to, one row per rental. An exit already
// started comes first, since its entry is no longer in the list. `ofProperty`
// means both lists were already narrowed to one Property.
@Composable
internal fun ExitQuestion(
    candidates: List<ExitCandidate>,
    started: List<InspectionCard>,
    ofProperty: Boolean,
    onChoose: (ExitCandidate) -> Unit,
    onContinue: (InspectionCard) -> Unit,
    onElsewhere: () -> Unit,
) {
    if (candidates.isEmpty() && started.isEmpty()) {
        NoEntryHere(ofProperty, onElsewhere)
        return
    }
    val offset = remember { deviceUtcOffsetMinutes() }
    ListScreen {
        item(key = "heading") {
            when {
                candidates.isEmpty() -> ScreenHeading(StartStrings.exitStartedTitle, StartStrings.exitStartedBody)
                ofProperty -> ScreenHeading(StartStrings.exitOfProperty, StartStrings.exitBody)
                else -> ScreenHeading(StartStrings.propertyTitle, StartStrings.exitBody)
            }
        }
        items(started, key = { it.inspection.id }) { card ->
            ChoiceCard(
                title = card.propertyLabel.ifBlank { InspectionStrings.propertyRemoved },
                icon = Icons.Outlined.PhotoCamera,
                onClick = { onContinue(card) },
                supporting = StartStrings.exitStarted(InspectionStrings.progress(card)),
            )
        }
        items(candidates, key = { it.tenancyId }) { candidate ->
            ChoiceCard(
                title = candidate.propertyLabel,
                onClick = { onChoose(candidate) },
                supporting = StartStrings.entryConcluded(formatDeviceDate(candidate.entrySealedAtDevice, offset)),
            )
        }
        item(key = "elsewhere") {
            ChoiceCard(
                title = StartStrings.exitElsewhere,
                icon = Icons.Outlined.PhoneAndroid,
                onClick = onElsewhere,
                supporting = StartStrings.exitElsewhereBody,
            )
        }
    }
}

@Composable
private fun NoEntryHere(ofProperty: Boolean, onContinue: () -> Unit) = ScrollScreen(
    footer = { PrimaryButton(StartStrings.withoutComparison, onContinue) },
) {
    ScreenHeading(
        if (ofProperty) StartStrings.noEntryOfProperty else StartStrings.noEntryHere,
        StartStrings.noEntryBody,
    )
}
