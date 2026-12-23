package vault.ui.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import vault.local.AuthorProfile
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.BodyText
import vault.ui.components.ConfirmDialog
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.components.SecondaryButton
import vault.ui.components.rememberActionRunner
import vault.ui.components.rememberLoader
import vault.ui.shell.BackInterceptor
import vault.ui.shell.LocalMessenger

// What the user does not want to type again. Stored as it is typed, in a
// private file that never becomes part of an Inspection by itself.
@Composable
fun MyDataScreen(container: AppContainer) {
    val data = rememberLoader { openProfileForm(container) }
    val form = data.value
    if (form == null) LoadingForm(data.error, data::reload) else MyDataForm(container, form)
}

@Composable
private fun MyDataForm(container: AppContainer, form: ProfileForm) {
    val draft = form.draft
    val messenger = LocalMessenger.current
    val target = rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FormFocus(target) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var erasing by rememberSaveable { mutableStateOf(false) }

    KeepPending(draft)
    KeepForm(container, openProfile, PROFILE_FORM, form, { it == Route.MyData }) { stored ->
        when {
            !stored -> messenger.show(ReportDataStrings.notStored)
            draft.pending.isNotEmpty() -> messenger.show(ReportDataStrings.notSaved(draft.pending.keys.map { it.label }))
        }
    }
    BackInterceptor(container.navigator, enabled = draft.pending.isNotEmpty()) {
        leaving = true
        true
    }

    ScrollScreen(footer = {
        if (form.save.failed) ErrorNotice(ReportDataStrings.notStored, onRetry = { form.save.flushLater() })
        PrimaryButton(ReportDataStrings.done, { if (draft.pending.isEmpty()) container.navigator.up() else leaving = true })
    }) {
        ScreenHeading(MyDataStrings.title, MyDataStrings.body)
        IdentityCard(form, focus)
        ContactCard(form, focus)
        CouncilCard(form, focus)
        StandardTexts(form, focus)
        if (draft.value != AuthorProfile()) {
            SecondaryButton(MyDataStrings.erase, { erasing = true }, icon = Icons.Outlined.DeleteOutline, destructive = true)
        }
    }

    if (erasing) EraseDialog(form, onDismiss = { erasing = false })
    if (leaving) {
        LeaveFormDialog(
            fields = draft.pending.keys.map { it.label },
            reasons = draft.pending.keys.mapNotNull { form.problem(it)?.text },
            onLeave = {
                leaving = false
                draft.discardPending()
                container.navigator.up()
            },
            onFix = {
                leaving = false
                focus.target = draft.pending.keys.firstOrNull()?.name
            },
        )
    }
}

@Composable
private fun EraseDialog(form: ProfileForm, onDismiss: () -> Unit) {
    val action = rememberActionRunner()
    val messenger = LocalMessenger.current
    ConfirmDialog(
        title = MyDataStrings.eraseTitle,
        confirmLabel = MyDataStrings.erase,
        destructive = true,
        busy = action.busy,
        onDismiss = onDismiss,
        onConfirm = {
            action.run {
                form.erase()
                onDismiss()
                messenger.show(MyDataStrings.erased)
            }
        },
    ) {
        BodyText(MyDataStrings.eraseBody)
        ErrorNotice(action.error)
    }
}
