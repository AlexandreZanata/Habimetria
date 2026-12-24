package vault.ui.photos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vault.local.FindingRow
import vault.local.LocalSession
import vault.local.ProblemOption
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ButtonPair
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.LoadedContent
import vault.ui.components.LoadingSkeleton
import vault.ui.components.PrimaryButton
import vault.ui.components.SecondaryButton
import vault.ui.components.SkeletonAction
import vault.ui.components.StoredPhoto
import vault.ui.components.SupportingText
import vault.ui.components.VaultSheet
import vault.ui.components.VaultTextField
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader

private class ProblemChoices(val types: List<ProblemOption>, val rotation: Int)

// Marks a problem on one photo, or edits `finding`. After saving or
// removing it calls `onSaved` and then `onDismiss`. Leaving without
// saving changes nothing: the photo is already safe and the note waits.
@Composable
fun ProblemSheet(
    container: AppContainer,
    roomId: String,
    evidenceId: String,
    finding: FindingRow?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val session = container.session
    val problem = finding?.findingId ?: evidenceId
    val storedNote = finding?.note.orEmpty()
    var code by rememberSaveable(problem) { mutableStateOf(problemDrafts.of(problem)?.code ?: finding?.code) }
    var note by rememberSaveable(problem) { mutableStateOf(problemDrafts.of(problem)?.note ?: storedNote) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val choices = rememberLoader(evidenceId, finding?.findingId) { session.problemChoices(roomId, evidenceId, finding) }
    val action = rememberActionRunner()
    fun commit(work: suspend LocalSession.() -> Unit) = action.run {
        withContext(Dispatchers.Default) { session.work() }
        problemDrafts.forget(problem)
        onSaved()
        onDismiss()
    }

    VaultSheet(
        if (finding == null) PhotosStrings.problemTitle else PhotosStrings.editProblem,
        onDismiss = {
            problemDrafts.closed(problem, code, note, storedNote)
            onDismiss()
        },
        busy = action.busy,
    ) {
        LoadedContent(choices, skeleton = { LoadingSkeleton { SkeletonAction(height = 140.dp); SkeletonAction() } }) { loaded ->
            StoredPhoto(
                session, evidenceId, PhotosStrings.problemPhoto,
                Modifier.fillMaxWidth().height(140.dp).clip(MaterialTheme.shapes.medium), rotation = loaded.rotation,
            )
            ChipGroup {
                loaded.types.forEach { type ->
                    ChoiceChip(type.label, selected = type.code == code, onClick = { code = type.code }, enabled = !action.busy)
                }
            }
        }
        VaultTextField(
            value = note,
            onValueChange = { note = it },
            label = PhotosStrings.detail,
            helper = PhotosStrings.detailExample,
            enabled = !action.busy,
            singleLine = false,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
        )
        if (!removing) ErrorNotice(action.error)
        if (code == null) SupportingText(PhotosStrings.chooseType)
        val save = @Composable {
            PrimaryButton(PhotosStrings.saveProblem, enabled = code != null && !action.busy, onClick = {
                code?.let { chosen ->
                    commit {
                        if (finding == null) repository.addFindingWithCode(roomId, evidenceId, chosen, note.trim())
                        else repository.updateFinding(finding.findingId, chosen, note.trim())
                    }
                }
            })
        }
        if (finding == null) {
            save()
        } else {
            ButtonPair({ SecondaryButton(PhotosStrings.removeProblem, { removing = true }, enabled = !action.busy, destructive = true) }, save)
        }
    }
    if (removing && finding != null) {
        ConfirmDialog(
            title = PhotosStrings.removeProblemTitle,
            confirmLabel = PhotosStrings.removeProblem,
            destructive = true,
            busy = action.busy,
            onDismiss = { removing = false },
            onConfirm = { commit { repository.deleteFinding(finding.findingId) } },
        ) {
            BodyText(PhotosStrings.removeProblemBody)
            ErrorNotice(action.error)
        }
    }
}

// Active types, plus the one already chosen when it was hidden later.
private suspend fun LocalSession.problemChoices(roomId: String, evidenceId: String, finding: FindingRow?): ProblemChoices {
    val active = findingProblems.listActive()
    val hidden = finding?.takeIf { row -> active.none { it.code == row.code } }
        ?.let { ProblemOption(it.code, it.label, active = false, builtin = false) }
    val rotation = repository.evidencesForRoom(roomId).firstOrNull { it.id == evidenceId }?.displayRotation ?: 0
    return ProblemChoices(active + listOfNotNull(hidden), rotation)
}
