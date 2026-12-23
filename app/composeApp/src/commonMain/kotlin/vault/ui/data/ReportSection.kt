package vault.ui.data

import vault.local.ReportField
import vault.ui.data.ReportInput.*

// The technical form, in the order it is read. `inputs` are typed values;
// `others` are the choices, the file and the declarations of the section.
internal enum class ReportSection(val inputs: List<ReportInput>, private val others: List<ReportField> = emptyList()) {
    SERVICE(listOf(PARTICIPANTS, PURPOSE, INSPECTION_DATE, MUNICIPALITY, PROPERTY_STATE, CONTRACT)),
    AUTHOR(
        listOf(AUTHOR_NAME, AUTHOR_TITLE, COUNCIL_STATE, REGISTRATION, ORGANIZATION, CPF, EMAIL, PHONE),
        listOf(ReportField.COUNCIL),
    ),
    RESPONSIBILITY(listOf(RESPONSIBILITY_REFERENCE), listOf(ReportField.RESPONSIBILITY_DOCUMENT, ReportField.RESPONSIBILITY_ACK)),
    SCOPE_AND_METHOD(listOf(SCOPE, METHODS, LIMITATIONS, DOCUMENTS_REVIEWED)),
    CONCLUSION(listOf(SUMMARY, ANALYSIS, CONCLUSIONS, RECOMMENDATIONS)),
    SOURCES(listOf(REFERENCES, STANDARDS, KEYWORDS, CONSULTATION_SOURCE, CONSULTATION_DATE)),
    APPEARANCE(emptyList()),
    DECLARATIONS(emptyList(), listOf(ReportField.ATTRIBUTIONS_ACK, ReportField.STANDARDS_ACK, ReportField.AUTHOR_ACK)),
    ;

    val keys: Set<String> = inputs.map { it.key }.toSet() + others.map { it.name }

    companion object {
        // Null for what belongs to the whole form, such as its total size.
        fun of(key: String): ReportSection? = entries.firstOrNull { key in it.keys }
    }
}

// The rental form: a short part, then everything else under `Mais campos`.
internal object RentalFields {
    val short = listOf(INSPECTION_DATE, AUTHOR_NAME, AUTHOR_ROLE, PARTICIPANTS, MUNICIPALITY, PROPERTY_STATE)
    val more = listOf(CONTRACT, ORGANIZATION, AUTHOR_TITLE, CPF, EMAIL, PHONE, SUMMARY, LIMITATIONS)

    // Present in the report only while the user wants to be identified.
    val identity = listOf(AUTHOR_NAME, AUTHOR_ROLE, AUTHOR_TITLE, ORGANIZATION, CPF, EMAIL, PHONE)
}

internal fun formInputs(technical: Boolean): Set<ReportInput> =
    if (technical) ReportSection.entries.flatMap { it.inputs }.toSet() else (RentalFields.short + RentalFields.more).toSet()
