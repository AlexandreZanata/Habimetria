package vault.ui.property

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import vault.local.PREVIEW_MAX_EDGE
import vault.local.db.LocalProperty
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.BodyText
import vault.ui.components.ChipGroup
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.QuietButton
import vault.ui.components.ScreenHeading
import vault.ui.components.rememberActionRunner

private const val COVER_RATIO = 2f

// Which Property this is: cover, name and address. The page reloads by
// itself after a cover change, through CoverRevision.
@Composable
internal fun PropertyHeader(container: AppContainer, property: LocalProperty) {
    val action = rememberActionRunner()
    var removing by rememberSaveable { mutableStateOf(false) }
    val hasCover = property.photoPath != null
    PropertyCover(
        container.session, property,
        Modifier.fillMaxWidth().aspectRatio(COVER_RATIO).clip(MaterialTheme.shapes.large),
        contentDescription = PropertyStrings.coverDescription,
        maxEdge = PREVIEW_MAX_EDGE,
    )
    ChipGroup {
        QuietButton(
            when {
                action.busy -> Strings.saving
                hasCover -> PropertyStrings.changeCover
                else -> PropertyStrings.chooseCover
            },
            onClick = {
                action.run {
                    if (container.chooseCover(property.id) == CoverOutcome.UNUSABLE) action.error = PropertyStrings.coverFailed
                }
            },
            icon = Icons.Outlined.PhotoLibrary,
            enabled = !action.busy,
        )
        if (hasCover) {
            QuietButton(
                PropertyStrings.removeCover, { removing = true }, icon = Icons.Outlined.DeleteOutline,
                enabled = !action.busy, destructive = true,
            )
        }
    }
    if (!removing) ErrorNotice(action.error)
    ScreenHeading(property.nickname.ifBlank { property.address }, property.address.takeIf { property.nickname.isNotBlank() })
    if (removing) {
        ConfirmDialog(
            title = PropertyStrings.removeCoverTitle,
            confirmLabel = PropertyStrings.removeCover,
            destructive = true,
            busy = action.busy,
            onDismiss = { removing = false },
            onConfirm = {
                action.run {
                    container.removeCover(property.id)
                    removing = false
                }
            },
        ) {
            BodyText(PropertyStrings.removeCoverBody)
            ErrorNotice(action.error)
        }
    }
}
