package vault.ui.verify

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.DeclarationCheck
import vault.local.deviceUtcOffsetMinutes
import vault.ui.components.ButtonPair
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SupportingText

// One declaration of a Report. `onCompare` appears while the person who
// signed is not on the user's list yet.
@Composable
internal fun DeclarationCard(item: DeclarationCheck, known: SignerKnown, onCompare: (() -> Unit)? = null) {
    val offset = remember { deviceUtcOffsetMinutes() }
    var details by rememberSaveable(item.keyId, item.createdAtDevice) { mutableStateOf(false) }
    PanelCard {
        Text(DeclarationText.title(item.intent), style = MaterialTheme.typography.titleMedium)
        val who = listOf(item.actorName.ifBlank { DeclarationText.noName }, item.actorRole).filter(String::isNotBlank)
        Text(who.joinToString(" · "), style = MaterialTheme.typography.bodyLarge)
        if (item.note.isNotBlank()) SupportingText(item.note)
        DetailLines(declarationLines(item, known, offset))
        if (details) DetailLines(technicalLines(item))
        val toggle = @Composable {
            SecondaryButton(if (details) DeclarationText.hideDetails else DeclarationText.showDetails, { details = !details })
        }
        if (known == SignerKnown.UNKNOWN && item.valid && onCompare != null) {
            ButtonPair(toggle, { SecondaryButton(IssuerStrings.compareAction, onCompare) })
        } else {
            toggle()
        }
    }
}

private fun technicalLines(item: DeclarationCheck): List<DetailLine> = listOfNotNull(
    item.certificate?.let { DetailLine(DeclarationText.subject, it.subject) },
    item.certificate?.let { DetailLine(DeclarationText.issuer, it.issuer) },
    DetailLine(DeclarationText.code, deviceCode(item.keyId)),
)
