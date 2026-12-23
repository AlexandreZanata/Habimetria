package vault.ui.data

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vault.local.ReportField
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.SupportingText
import vault.ui.components.SwitchRow

private const val STANDARD = "standard"
private const val DETAIL = "detail"

// Council and document type are one choice: CAU issues RRT, CREA issues ART.
// A rental report has no use for either, so there it can also be cleared.
internal enum class Council(val code: String, val document: String, val label: String) {
    CAU("CAU", "RRT", ReportDataStrings.cau),
    CREA("CREA", "ART", ReportDataStrings.crea),
}

@Composable
internal fun ChoiceGroup(title: String, modifier: Modifier = Modifier, problem: String? = null, chips: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        ChipGroup { chips() }
        if (problem != null) {
            Text(problem, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun CouncilChips(selected: Council?, modifier: Modifier = Modifier, problem: String? = null, onSelect: (Council) -> Unit) =
    ChoiceGroup(ReportDataStrings.council, modifier, problem) {
        Council.entries.forEach { ChoiceChip(it.label, selected == it, onClick = { onSelect(it) }) }
    }

@Composable
internal fun CouncilChoice(view: ReportView) {
    val draft = view.draft
    val selected = Council.entries.firstOrNull { it.code == draft.value.council && it.document == draft.value.responsibilityType }
    CouncilChips(
        selected, Modifier.focusTarget(view.focus, ReportField.COUNCIL.name, byTap = true), problem = view.missing(ReportField.COUNCIL),
    ) { council ->
        val next = council.takeUnless { it == selected && !draft.technical }
        draft.change { it.copy(council = next?.code.orEmpty(), responsibilityType = next?.document.orEmpty()) }
    }
}

@Composable
internal fun PhotoSizeChoice(view: ReportView) {
    val layout = view.draft.value.photoLayout
    ChoiceGroup(ReportDataStrings.photoSize) {
        listOf(STANDARD to ReportDataStrings.photoStandard, DETAIL to ReportDataStrings.photoLarge).forEach { (code, label) ->
            ChoiceChip(label, selected = layout == code, onClick = { view.draft.change { it.copy(photoLayout = code) } })
        }
    }
}

// CPF, e-mail and phone, with what happens to the CPF said before it is
// typed.
@Composable
internal fun ContactFields(view: ReportView) {
    SupportingText(ReportDataStrings.cpfNotice)
    ReportInputField(view, ReportInput.CPF)
    val identification = view.draft.value.identification
    if (identification?.cpf.orEmpty().isNotBlank()) {
        SwitchRow(ReportDataStrings.showCpfInPdf, identification?.exposeCpf == true, { on ->
            view.draft.change { it.copy(identification = it.identification?.copy(exposeCpf = on)) }
        })
    }
    ReportInputField(view, ReportInput.EMAIL)
    ReportInputField(view, ReportInput.PHONE)
}
