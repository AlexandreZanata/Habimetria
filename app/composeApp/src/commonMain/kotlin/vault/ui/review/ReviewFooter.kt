package vault.ui.review

import androidx.compose.runtime.Composable
import vault.ui.components.BusyStatus
import vault.ui.components.PrimaryButton
import vault.ui.components.SupportingText

// The pinned button and, above it, why it is not `Finalizar vistoria`.
@Composable
internal fun ReviewFooter(
    action: ReviewAction,
    onPhotos: () -> Unit,
    onData: (field: String?) -> Unit,
    onSavePhoto: () -> Unit,
    onReload: () -> Unit,
    onSeeDamaged: () -> Unit,
    onFinish: () -> Unit,
) {
    when (action) {
        is ReviewAction.Working -> BusyStatus(ReviewStrings.working(action.stage))
        ReviewAction.SavingPhoto -> Explained(ReviewStrings.savingPhoto, ReviewStrings.finish, null)
        ReviewAction.UnsavedPhoto -> Explained(ReviewStrings.unsavedPhoto, ReviewStrings.savePhoto, onSavePhoto)
        ReviewAction.NoPhotos -> Explained(ReviewStrings.noPhotos, ReviewStrings.finish, null)
        ReviewAction.UnsavedData -> Explained(ReviewStrings.unsavedData, ReviewStrings.saveData, onReload)
        ReviewAction.BrokenData -> Explained(ReviewStrings.brokenData, ReviewStrings.finish, null)
        is ReviewAction.CompleteData ->
            PrimaryButton(ReviewStrings.completeData(action.count), { onData(action.first.name) })
        is ReviewAction.DamagedPhotos -> PrimaryButton(ReviewStrings.seeDamaged(action.count), onSeeDamaged)
        ReviewAction.TooManyPhotos -> Explained(ReviewStrings.tooManyPhotos, ReviewStrings.chooseToDelete, onPhotos)
        ReviewAction.TooLarge -> Explained(ReviewStrings.tooLarge, ReviewStrings.chooseToDelete, onPhotos)
        ReviewAction.Finish -> PrimaryButton(ReviewStrings.finish, onFinish)
    }
}

// Disabled when there is nothing this button could do about it.
@Composable
private fun Explained(reason: String, label: String, onClick: (() -> Unit)?) {
    SupportingText(reason)
    PrimaryButton(label, onClick ?: {}, enabled = onClick != null)
}
