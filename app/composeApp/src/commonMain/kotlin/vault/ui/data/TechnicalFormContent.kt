package vault.ui.data

import androidx.compose.runtime.Composable
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow

// The technical report, one card per section, in the order it is printed.
@Composable
internal fun TechnicalFormContent(view: ReportView, open: List<String>, onToggle: (ReportSection) -> Unit) {
    val draft = view.draft
    ReportSection.entries.forEach { section ->
        val missing = draft.openIn(section)
        FormSection(
            title = ReportLabels.section(section, draft.value),
            status = if (missing == 0) ReportDataStrings.complete else ReportDataStrings.missing(missing),
            expanded = section.name in open,
            onToggle = { onToggle(section) },
            complete = missing == 0,
        ) { SectionContent(view, section) }
    }
    LeftoverFields(view)
}

@Composable
private fun SectionContent(view: ReportView, section: ReportSection) = when (section) {
    ReportSection.SERVICE -> ServiceFields(view)
    ReportSection.AUTHOR -> AuthorFields(view)
    ReportSection.RESPONSIBILITY -> ResponsibilityFields(view)
    ReportSection.SCOPE_AND_METHOD -> ScopeFields(view)
    ReportSection.CONCLUSION -> ConclusionFields(view)
    ReportSection.SOURCES -> SourceFields(view)
    ReportSection.APPEARANCE -> PhotoSizeChoice(view)
    ReportSection.DECLARATIONS -> DeclarationFields(view)
}

@Composable
private fun ServiceFields(view: ReportView) {
    ReportInputField(view, ReportInput.PARTICIPANTS)
    ReportInputField(view, ReportInput.PURPOSE, answered = true)
    SuggestedAnswers(view, ReportInput.PURPOSE, ReportSuggestions.purposes)
    ReportInputField(view, ReportInput.INSPECTION_DATE)
    ReportInputField(view, ReportInput.MUNICIPALITY)
    ReportInputField(view, ReportInput.PROPERTY_STATE)
    ReportInputField(view, ReportInput.CONTRACT)
}

@Composable
private fun AuthorFields(view: ReportView) {
    ReportInputField(view, ReportInput.AUTHOR_NAME)
    ReportInputField(view, ReportInput.AUTHOR_TITLE, answered = true)
    SuggestedAnswers(view, ReportInput.AUTHOR_TITLE, ReportSuggestions.titles)
    CouncilChoice(view)
    ReportInputField(view, ReportInput.COUNCIL_STATE)
    ReportInputField(view, ReportInput.REGISTRATION)
    ReportInputField(view, ReportInput.ORGANIZATION)
    SectionTitle(ReportDataStrings.contactTitle)
    ContactFields(view)
    KeepProfile(view.form)
}

@Composable
private fun ResponsibilityFields(view: ReportView) {
    ReportInputField(view, ReportInput.RESPONSIBILITY_REFERENCE)
    ReportDocumentField(view)
    DeclarationRow(
        view, ReportDeclaration.RESPONSIBILITY,
        enabled = view.draft.value.responsibilityDocument != null,
        waiting = ReportDataStrings.needsDocument,
    )
}

@Composable
private fun ScopeFields(view: ReportView) {
    ReportInputField(view, ReportInput.SCOPE, answered = true)
    SuggestedText(view, ReportInput.SCOPE, ReportSuggestions.scope(view.form.facts))
    ReportInputField(view, ReportInput.METHODS, answered = true)
    SuggestedText(view, ReportInput.METHODS, ReportSuggestions.methods)
    ReportInputField(view, ReportInput.LIMITATIONS, answered = true)
    SuggestedText(view, ReportInput.LIMITATIONS, ReportSuggestions.limitations)
    ReportInputField(view, ReportInput.DOCUMENTS_REVIEWED)
}

@Composable
private fun ConclusionFields(view: ReportView) {
    ReportInputField(view, ReportInput.SUMMARY, answered = true)
    SuggestedText(view, ReportInput.SUMMARY, ReportSuggestions.summary(view.form.facts))
    ReportInputField(view, ReportInput.ANALYSIS)
    ReportInputField(view, ReportInput.CONCLUSIONS)
    ReportInputField(view, ReportInput.RECOMMENDATIONS)
}

@Composable
private fun SourceFields(view: ReportView) {
    ReportInputField(view, ReportInput.REFERENCES)
    ReportInputField(view, ReportInput.STANDARDS)
    ReportInputField(view, ReportInput.KEYWORDS)
    SwitchRow(ReportDataStrings.consult, view.draft.consulted, view.draft::consult, supporting = ReportDataStrings.consultHint)
    if (view.draft.consulted) {
        ReportInputField(view, ReportInput.CONSULTATION_SOURCE)
        ReportInputField(view, ReportInput.CONSULTATION_DATE)
    }
}

@Composable
private fun DeclarationFields(view: ReportView) {
    listOf(ReportDeclaration.ATTRIBUTIONS, ReportDeclaration.STANDARDS, ReportDeclaration.AUTHOR).forEach {
        DeclarationRow(view, it)
    }
    SupportingText(ReportDataStrings.declarationsNote)
}
