package vault.ui.data

import vault.local.ReportDetails
import vault.local.ReportField

// Name of each field. The same value is asked in different words of who
// rents and of who signs a technical report.
internal object ReportLabels {
    fun section(section: ReportSection, details: ReportDetails): String = when (section) {
        ReportSection.SERVICE -> "Serviço"
        ReportSection.AUTHOR -> "Responsável técnico"
        ReportSection.RESPONSIBILITY -> documentType(details)
        ReportSection.SCOPE_AND_METHOD -> "Escopo e método"
        ReportSection.CONCLUSION -> "Análise e conclusões"
        ReportSection.SOURCES -> "Referências"
        ReportSection.APPEARANCE -> "Aparência do PDF"
        ReportSection.DECLARATIONS -> "Declarações do responsável"
    }

    // ART or RRT follows the council; both until it is chosen.
    fun documentType(details: ReportDetails): String = details.responsibilityType.ifBlank { "ART/RRT" }

    // With the optional mark of the technical form.
    fun field(input: ReportInput, technical: Boolean, details: ReportDetails): String {
        val label = name(input, technical, details)
        return if (technical && input in optionalInTechnical) ReportDataStrings.optional(label) else label
    }

    fun name(input: ReportInput, technical: Boolean, details: ReportDetails): String = when (input) {
        ReportInput.PARTICIPANTS -> if (technical) "Contratante e participantes" else "Quem mais participa da vistoria"
        ReportInput.PURPOSE -> "Finalidade"
        ReportInput.INSPECTION_DATE -> "Data da vistoria"
        ReportInput.MUNICIPALITY -> if (technical) "Município do imóvel" else "Cidade"
        ReportInput.PROPERTY_STATE -> if (technical) "UF do imóvel" else "UF"
        ReportInput.CONTRACT -> if (technical) "Contrato ou proposta" else "Número do contrato"
        ReportInput.AUTHOR_NAME -> if (technical) "Nome completo" else "Seu nome"
        ReportInput.AUTHOR_TITLE -> if (technical) "Título profissional" else "Profissão ou título"
        ReportInput.AUTHOR_ROLE -> "Sua relação com o imóvel"
        ReportInput.COUNCIL_STATE -> "UF do conselho"
        ReportInput.REGISTRATION -> "Número do registro"
        ReportInput.ORGANIZATION -> "Empresa"
        ReportInput.EMAIL -> "E-mail"
        ReportInput.PHONE -> "Telefone"
        ReportInput.CPF -> "CPF"
        ReportInput.RESPONSIBILITY_REFERENCE -> "Número da ${documentType(details)}"
        ReportInput.SCOPE -> "Objeto e escopo"
        ReportInput.METHODS -> "Métodos"
        ReportInput.LIMITATIONS -> if (technical) "Limitações e áreas sem acesso" else "Áreas sem acesso ou não vistoriadas"
        ReportInput.DOCUMENTS_REVIEWED -> "Documentos consultados"
        ReportInput.SUMMARY -> if (technical) "Resumo" else "Observações gerais"
        ReportInput.ANALYSIS -> "Análise"
        ReportInput.CONCLUSIONS -> "Conclusões"
        ReportInput.RECOMMENDATIONS -> "Recomendações"
        ReportInput.REFERENCES -> "Referências usadas"
        ReportInput.STANDARDS -> "Normas citadas"
        ReportInput.KEYWORDS -> "Palavras-chave"
        ReportInput.CONSULTATION_SOURCE -> "Fonte consultada"
        ReportInput.CONSULTATION_DATE -> "Data da consulta"
    }

    // Name of something that is missing, wherever it is listed.
    fun name(field: ReportField, technical: Boolean, details: ReportDetails): String {
        ReportInput.entries.firstOrNull { it.field == field }?.let { return name(it, technical, details) }
        return when (field) {
            ReportField.TOTAL_LENGTH -> "Tamanho dos textos"
            ReportField.COUNCIL -> ReportDataStrings.council
            ReportField.RESPONSIBILITY_DOCUMENT -> ReportDataStrings.document(documentType(details))
            ReportField.RESPONSIBILITY_ACK -> "Declaração da ${documentType(details)}"
            ReportField.ATTRIBUTIONS_ACK -> "Declaração de habilitação e atribuições"
            ReportField.STANDARDS_ACK -> "Declaração de revisão das normas"
            ReportField.AUTHOR_ACK -> "Declaração de autoria"
            else -> ReportDataStrings.title
        }
    }

    private val optionalInTechnical = setOf(
        ReportInput.PARTICIPANTS, ReportInput.MUNICIPALITY, ReportInput.PROPERTY_STATE, ReportInput.CONTRACT,
        ReportInput.ORGANIZATION, ReportInput.EMAIL, ReportInput.PHONE, ReportInput.CPF,
        ReportInput.DOCUMENTS_REVIEWED, ReportInput.RECOMMENDATIONS, ReportInput.STANDARDS, ReportInput.KEYWORDS,
    )
}
