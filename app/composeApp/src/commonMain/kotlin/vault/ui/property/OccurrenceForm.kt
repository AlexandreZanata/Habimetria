package vault.ui.property

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import vault.local.MAX_OCCURRENCE_TITLE
import vault.ui.components.ActionRunner
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.QuietButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SupportingText
import vault.ui.components.VaultTextField

// One question: what happened. The record is created before the camera
// opens, so a photo always has somewhere to go.
@Composable
internal fun OccurrenceForm(
    draft: OccurrenceDraft,
    saving: ActionRunner,
    onChange: (OccurrenceDraft) -> Unit,
    onSave: (withPhoto: Boolean) -> Unit,
) {
    var tried by rememberSaveable { mutableStateOf(false) }
    val missing = draft.title.isBlank()
    val save = { withPhoto: Boolean ->
        tried = true
        if (!missing) onSave(withPhoto)
    }
    ScrollScreen(
        footer = {
            ErrorNotice(saving.error)
            PrimaryButton(
                OccurrenceStrings.saveAndPhotograph, { save(true) }, icon = Icons.Outlined.PhotoCamera, enabled = !saving.busy,
            )
            QuietButton(OccurrenceStrings.saveOnly, { save(false) }, enabled = !saving.busy)
        },
    ) {
        ScreenHeading(OccurrenceStrings.new, OccurrenceStrings.formBody)
        VaultTextField(
            draft.title,
            { onChange(draft.copy(title = it.replace('\n', ' ').take(MAX_OCCURRENCE_TITLE))) },
            OccurrenceStrings.title,
            helper = OccurrenceStrings.titleExample,
            error = if (tried && missing) OccurrenceStrings.titleMissing else null,
            enabled = !saving.busy,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        VaultTextField(
            draft.details, { onChange(draft.copy(details = it)) }, OccurrenceStrings.details,
            enabled = !saving.busy,
            singleLine = false,
            minLines = 4,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
        )
        SupportingText(OccurrenceStrings.textIsFinal)
    }
}
