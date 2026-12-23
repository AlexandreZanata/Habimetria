package vault.ui.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import vault.ui.components.PanelCard
import vault.ui.components.SecondaryButton
import vault.ui.components.SectionTitle
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow

@Composable
private fun ProfileField(form: ProfileForm, focus: FormFocus, input: ProfileInput) = FormField(
    style = input.style,
    label = input.label,
    text = form.draft.text(input),
    onChange = { form.draft.type(input, it) },
    modifier = Modifier.focusTarget(focus, input.name),
    problem = form.problem(input),
)

@Composable
internal fun IdentityCard(form: ProfileForm, focus: FormFocus) = PanelCard {
    SectionTitle(MyDataStrings.identification)
    ProfileField(form, focus, ProfileInput.NAME)
    ProfileField(form, focus, ProfileInput.TITLE)
    ProfileField(form, focus, ProfileInput.COMPANY)
    SwitchRow(
        MyDataStrings.rental, form.draft.value.useInRental,
        { on -> form.draft.change { it.copy(useInRental = on) } }, supporting = MyDataStrings.rentalHint,
    )
}

@Composable
internal fun ContactCard(form: ProfileForm, focus: FormFocus) = PanelCard {
    SectionTitle(MyDataStrings.contact)
    ProfileField(form, focus, ProfileInput.EMAIL)
    ProfileField(form, focus, ProfileInput.PHONE)
    val remembers = form.draft.value.rememberCpf
    SwitchRow(MyDataStrings.rememberCpf, remembers, form::rememberCpf, supporting = MyDataStrings.rememberCpfHint)
    if (remembers) ProfileField(form, focus, ProfileInput.CPF)
}

@Composable
internal fun CouncilCard(form: ProfileForm, focus: FormFocus) = PanelCard {
    SectionTitle(MyDataStrings.council)
    SupportingText(MyDataStrings.councilHint)
    val selected = Council.entries.firstOrNull { it.code == form.draft.value.council }
    // Tapping the chosen one again clears it.
    CouncilChips(selected) { council ->
        form.draft.change { it.copy(council = council.takeUnless { chosen -> chosen == selected }?.code.orEmpty()) }
    }
    ProfileField(form, focus, ProfileInput.COUNCIL_STATE)
    ProfileField(form, focus, ProfileInput.REGISTRATION)
}

@Composable
internal fun StandardTexts(form: ProfileForm, focus: FormFocus) {
    var open by rememberSaveable { mutableStateOf(false) }
    val texts = listOf(ProfileInput.METHODS, ProfileInput.LIMITATIONS, ProfileInput.REFERENCES, ProfileInput.STANDARDS)
    val filled = texts.count { form.draft.text(it).isNotBlank() }
    FormSection(
        title = MyDataStrings.texts,
        status = if (filled == 0) MyDataStrings.textsHint else ReportDataStrings.filled(filled),
        expanded = open,
        onToggle = { open = !open },
    ) {
        if (filled > 0) SupportingText(MyDataStrings.textsHint)
        texts.forEach { input ->
            ProfileField(form, focus, input)
            val suggestion = suggestionFor(input)
            if (suggestion != null && form.draft.text(input).isBlank()) {
                SecondaryButton(ReportDataStrings.useSuggestion, { form.draft.type(input, suggestion) })
            }
        }
    }
}

private fun suggestionFor(input: ProfileInput): String? = when (input) {
    ProfileInput.METHODS -> ReportSuggestions.methods
    ProfileInput.LIMITATIONS -> ReportSuggestions.limitations
    else -> null
}
