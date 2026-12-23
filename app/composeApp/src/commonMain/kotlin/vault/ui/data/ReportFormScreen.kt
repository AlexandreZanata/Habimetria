package vault.ui.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import vault.local.ReportField
import vault.nav.Route
import vault.ui.AppContainer
import vault.ui.components.ErrorNotice
import vault.ui.components.PrimaryButton
import vault.ui.components.ScreenHeading
import vault.ui.components.ScrollScreen
import vault.ui.shell.BackInterceptor
import vault.ui.shell.LocalMessenger

private const val MORE = "more"

// Keyed by the kind and not by the form object, whose identity changes
// with the process and would lose the saved state of this screen.
@Composable
internal fun ReportFormScreen(container: AppContainer, form: ReportForm, field: String?) = key(form.draft.kind) {
    val draft = form.draft
    val messenger = LocalMessenger.current
    var asked by rememberSaveable { mutableStateOf(field != null) }
    val target = rememberSaveable { mutableStateOf(field) }
    val focus = remember { FormFocus(target) }
    var open by rememberSaveable { mutableStateOf(initiallyOpen(draft, field)) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    val view = remember(form, asked) { ReportView(form, focus, asked) }
    val names = draft.pending.keys.map { ReportLabels.name(it, draft.technical, draft.value) }

    KeepPending(draft)
    KeepForm(container, openReports, form.inspectionId, form, { it is Route.ReportData && it.inspectionId == form.inspectionId }) { stored ->
        when {
            !stored -> messenger.show(ReportDataStrings.notStored)
            draft.pending.isNotEmpty() -> messenger.show(
                ReportDataStrings.notSaved(draft.pending.keys.map { ReportLabels.name(it, draft.technical, draft.value) }),
            )
        }
    }
    ConfirmAgainMessage(draft)

    fun goTo(key: String) {
        open = (open + listOfNotNull(sectionKey(draft, key))).distinct()
        asked = true
        focus.target = key
    }
    BackInterceptor(container.navigator, enabled = draft.pending.isNotEmpty()) {
        leaving = true
        true
    }

    ScrollScreen(footer = {
        if (form.save.failed) ErrorNotice(ReportDataStrings.notStored, onRetry = { form.save.flushLater() })
        val next = nextOpenKey(draft.openKeys, focus.last)
        if (draft.technical && next != null) {
            PrimaryButton(ReportDataStrings.next(draft.openKeys.size), { goTo(next) })
        } else {
            PrimaryButton(ReportDataStrings.done, { if (draft.pending.isEmpty()) container.navigator.up() else leaving = true })
        }
    }) {
        ScreenHeading(ReportDataStrings.title, if (draft.technical) ReportDataStrings.technicalBody else ReportDataStrings.rentalBody)
        draft.issues.firstOrNull { it.field == ReportField.TOTAL_LENGTH }?.let {
            ErrorNotice(reportIssueText(it), Modifier.focusTarget(focus, it.field.name, byTap = true))
        }
        FillFromProfile(form)
        val toggle = { name: String -> open = if (name in open) open - name else open + name }
        if (draft.technical) {
            TechnicalFormContent(view, open, onToggle = { toggle(it.name) })
        } else {
            RentalFormContent(view, moreOpen = MORE in open, onToggleMore = { toggle(MORE) })
        }
    }

    if (leaving) {
        LeaveFormDialog(
            fields = names,
            reasons = draft.pending.keys.mapNotNull { draft.problem(it)?.text },
            onLeave = {
                leaving = false
                draft.discardPending()
                container.navigator.up()
            },
            onFix = {
                leaving = false
                draft.pending.keys.firstOrNull()?.let { goTo(it.key) }
            },
        )
    }
}

// Said once, when it happens; the declaration itself keeps saying it.
@Composable
private fun ConfirmAgainMessage(draft: ReportDraft) {
    val messenger = LocalMessenger.current
    var said by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(draft.toConfirm) {
        val now = draft.toConfirm.joinToString()
        if (now.isNotEmpty() && now != said) messenger.show(ReportDataStrings.confirmAgain(draft.toConfirm))
        said = now
    }
}

// The closed part of the form that holds a field, if any.
private fun sectionKey(draft: ReportDraft, key: String): String? = when {
    draft.technical -> ReportSection.of(key)?.name
    RentalFields.more.any { it.key == key } -> MORE
    else -> null
}

// Sections already complete start closed; a rental starts with its short
// part only, unless the user was sent to a field further down.
internal fun initiallyOpen(draft: ReportDraft, field: String?): List<String> {
    val asked = field?.let { sectionKey(draft, it) }
    val incomplete = if (draft.technical) ReportSection.entries.filter { draft.openIn(it) > 0 }.map { it.name } else emptyList()
    return (incomplete + listOfNotNull(asked)).distinct()
}

// The first open item after the last one visited, starting over at the end.
internal fun nextOpenKey(open: List<String>, last: String?): String? =
    open.firstOrNull { last == null || formOrder(it) > formOrder(last) } ?: open.firstOrNull()
