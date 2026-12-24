package vault.ui.data

import androidx.compose.runtime.Composable
import vault.ui.components.PanelCard
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow

// Who rents answers a few optional questions; the rest waits, closed,
// under `Mais campos`.
@Composable
internal fun RentalFormContent(view: ReportView, moreOpen: Boolean, onToggleMore: () -> Unit) {
    val draft = view.draft
    PanelCard {
        ReportInputField(view, ReportInput.INSPECTION_DATE)
        SwitchRow(ReportDataStrings.identify, draft.identified, draft::identify, supporting = ReportDataStrings.identifyHint)
        if (draft.identified) {
            ReportInputField(view, ReportInput.AUTHOR_NAME)
            ReportInputField(view, ReportInput.AUTHOR_ROLE, answered = true)
            SuggestedAnswers(view, ReportInput.AUTHOR_ROLE, ReportSuggestions.roles)
            KeepProfile(view.form)
        }
        ReportInputField(view, ReportInput.PARTICIPANTS)
        ReportInputField(view, ReportInput.MUNICIPALITY)
        ReportInputField(view, ReportInput.PROPERTY_STATE)
    }
    val filled = RentalFields.more.count { draft.text(it).isNotBlank() }
    FormSection(
        title = ReportDataStrings.moreFields,
        status = when {
            filled > 0 -> ReportDataStrings.filled(filled)
            draft.identified -> ReportDataStrings.moreFieldsIdentifiedHint
            else -> ReportDataStrings.moreFieldsHint
        },
        expanded = moreOpen,
        onToggle = onToggleMore,
    ) {
        ReportInputField(view, ReportInput.CONTRACT)
        if (draft.identified) {
            ReportInputField(view, ReportInput.ORGANIZATION)
            ReportInputField(view, ReportInput.AUTHOR_TITLE)
            ContactFields(view)
        }
        ReportInputField(view, ReportInput.SUMMARY)
        ReportInputField(view, ReportInput.LIMITATIONS)
        PhotoSizeChoice(view)
    }
    LeftoverFields(view)
    val confirmed = ReportDeclaration.AUTHOR.read(draft.value)
    if (confirmed || (draft.identified && draft.value.authorName.isNotBlank())) {
        DeclarationRow(view, ReportDeclaration.AUTHOR)
    }
}

// Everything that is part of the Inspection without a place of its own in
// this form, so nothing unseen is ever sealed.
@Composable
internal fun LeftoverFields(view: ReportView) {
    val draft = view.draft
    if (draft.leftovers.isEmpty() && !draft.hasLeftoverCouncil && !draft.hasLeftoverDocument) return
    PanelCard {
        SectionTitle(ReportDataStrings.leftovers)
        SupportingText(ReportDataStrings.leftoversBody)
        draft.leftovers.forEach { ReportInputField(view, it) }
        if (draft.hasLeftoverCouncil) CouncilChoice(view)
        if (draft.hasLeftoverDocument) LeftoverDocument(view)
    }
}
