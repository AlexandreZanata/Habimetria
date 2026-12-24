package vault.ui.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind
import vault.ui.components.CheckRow
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.SecondaryButton

// What every part of the report form needs. `asked` is true once the user
// wants to see what is missing.
@Stable
internal class ReportView(val form: ReportForm, val focus: FormFocus, val asked: Boolean) {
    val draft: ReportDraft get() = form.draft

    fun label(input: ReportInput) = ReportLabels.field(input, draft.technical, draft.value)
}

@Composable
internal fun ReportInputField(view: ReportView, input: ReportInput, answered: Boolean = false) = FormField(
    style = input.style,
    label = view.label(input),
    text = view.draft.text(input),
    onChange = { view.draft.type(input, it) },
    modifier = Modifier.focusTarget(view.focus, input.key, byTap = answered && view.draft.text(input).isBlank()),
    problem = view.draft.problem(input),
    asked = view.asked,
)

// Offered only while the field is empty: it never replaces typed text.
@Composable
internal fun SuggestedText(view: ReportView, input: ReportInput, text: String?) {
    if (text == null || view.draft.text(input).isNotBlank()) return
    SecondaryButton(ReportDataStrings.useSuggestion, { view.draft.type(input, text) })
}

// Common answers for a short field, which stays open to any other text.
@Composable
internal fun SuggestedAnswers(view: ReportView, input: ReportInput, answers: List<String>) {
    val current = view.draft.text(input)
    if (current.isNotBlank() && current !in answers) return
    ChipGroup {
        answers.forEach { answer ->
            ChoiceChip(answer, selected = current == answer, onClick = {
                view.draft.type(input, if (current == answer) "" else answer)
            })
        }
    }
}

@Composable
internal fun DeclarationRow(view: ReportView, declaration: ReportDeclaration, enabled: Boolean = true, waiting: String? = null) {
    val draft = view.draft
    val checked = declaration.read(draft.value)
    val missing = draft.issues.any { it.field == declaration.field }
    CheckRow(
        title = ReportDataStrings.declaration(declaration, draft.technical, ReportLabels.documentType(draft.value)),
        checked = checked,
        onCheckedChange = { draft.declare(declaration, it) },
        modifier = Modifier.focusTarget(view.focus, declaration.field.name, byTap = true),
        supporting = when {
            !enabled -> waiting
            declaration in draft.toConfirm -> ReportDataStrings.confirmAgain
            view.asked && missing -> reportIssueText(ReportIssue(declaration.field, ReportIssueKind.MISSING))
            else -> null
        },
        enabled = enabled,
    )
}

// Says why a choice without a text field still needs an answer.
internal fun ReportView.missing(field: ReportField): String? =
    draft.issues.firstOrNull { it.field == field && (asked || it.kind == ReportIssueKind.INVALID) }?.let(::reportIssueText)

internal fun Modifier.stateText(text: String): Modifier = semantics { stateDescription = text }
