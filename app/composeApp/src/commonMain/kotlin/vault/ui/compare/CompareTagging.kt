package vault.ui.compare

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.CompareTag
import vault.local.LocalSession
import vault.local.LocalValidationException
import vault.local.PositionPair
import vault.ui.components.ActionRunner
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ErrorNotice
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle

// From "nothing" to "most", the order a person thinks in.
internal val TAG_ORDER = listOf(CompareTag.NO_CHANGE, CompareTag.WEAR, CompareTag.CHANGED)

internal fun tagIcon(tag: CompareTag): ImageVector = when (tag) {
    CompareTag.NO_CHANGE -> Icons.Outlined.Check
    CompareTag.WEAR -> Icons.Outlined.History
    CompareTag.CHANGED -> Icons.AutoMirrored.Outlined.CompareArrows
}

// The user's own note about this pair; the app never fills it in.
@Composable
internal fun TagChooser(session: LocalSession, tenancyId: String?, pair: PositionPair, action: ActionRunner, onChanged: () -> Unit) {
    fun change(tag: CompareTag?) = action.run {
        withContext(Dispatchers.Default) { session.tagPair(tenancyId, pair, tag) }
        onChanged()
    }
    SectionTitle(CompareStrings.question)
    ChipGroup {
        TAG_ORDER.forEach { tag ->
            ChoiceChip(CompareStrings.tag(tag), pair.tag == tag, { change(tag) }, enabled = !action.busy)
        }
    }
    if (pair.tag != null) SecondaryButton(CompareStrings.clearTag, { change(null) }, enabled = !action.busy)
    ErrorNotice(action.error)
}

private suspend fun LocalSession.tagPair(tenancyId: String?, pair: PositionPair, tag: CompareTag?) {
    if (tag == null) {
        compare.clearTag(pair.exitRoomId, pair.category)
        return
    }
    compare.setTag(
        tenancyId ?: throw LocalValidationException("tenancy required"),
        pair.entryRoomId, pair.exitRoomId, pair.category, tag,
        pair.entryEvidence?.id, pair.exitEvidence?.id,
    )
}
