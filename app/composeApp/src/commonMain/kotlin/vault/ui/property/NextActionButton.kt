package vault.ui.property

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import vault.ui.AppContainer
import vault.ui.Strings
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.rememberActionRunner
import vault.ui.inspection.openInspection

// The pinned button of the Property page, named after what happens next.
@Composable
internal fun NextActionButton(
    container: AppContainer,
    next: PropertyAction,
    onNewInspection: () -> Unit,
    onExit: (Rental) -> Unit,
    onRestore: suspend () -> Unit,
) {
    val restoring = rememberActionRunner()
    ErrorNotice(restoring.error)
    when (next) {
        is PropertyAction.Continue -> PrimaryButton(
            TimelineStrings.continueDraft(next.card.inspection.kind),
            { container.navigator.openInspection(next.card) },
        )
        is PropertyAction.StartExit -> PrimaryButton(Strings.startExit, { onExit(next.rental) })
        PropertyAction.NewInspection -> PrimaryButton(Strings.newInspection, onNewInspection, icon = Icons.Filled.Add)
        PropertyAction.Restore -> PrimaryButton(PropertyStrings.restore, { restoring.run(onRestore) }, enabled = !restoring.busy)
    }
}
