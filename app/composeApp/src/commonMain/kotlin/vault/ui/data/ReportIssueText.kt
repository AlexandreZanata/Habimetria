package vault.ui.data

import vault.local.ReportField
import vault.local.ReportIssue
import vault.local.ReportIssueKind

private const val TOO_LONG = "Os textos passaram do limite do relatório. Reduza o maior deles."

// What to do about one missing or refused field, in one sentence. Used
// under the field and in Review, always next to the name of the field.
internal fun reportIssueText(issue: ReportIssue): String {
    val missing = issue.kind == ReportIssueKind.MISSING
    return when (issue.field) {
        ReportField.PROFILE -> ReportDataStrings.unreadable
        ReportField.TOTAL_LENGTH -> TOO_LONG
        ReportField.PURPOSE -> "Informe a finalidade."
        ReportField.INSPECTION_DATE -> if (missing) "Informe a data da vistoria." else "Escolha uma data válida."
        ReportField.AUTHOR_NAME -> "Informe o nome do responsável."
        ReportField.AUTHOR_TITLE -> "Informe o título profissional."
        ReportField.COUNCIL -> "Escolha CAU (RRT) ou CREA (ART)."
        ReportField.COUNCIL_STATE -> "Escolha a UF do conselho."
        ReportField.REGISTRATION -> "Informe o número do registro no conselho."
        ReportField.CPF -> "Confira os números do CPF ou deixe em branco."
        ReportField.EMAIL -> "Confira o e-mail ou deixe em branco."
        ReportField.PHONE -> "Use até 40 caracteres no telefone."
        ReportField.RESPONSIBILITY_REFERENCE -> "Informe o número do documento."
        ReportField.RESPONSIBILITY_DOCUMENT ->
            if (missing) "Anexe o PDF do documento." else "O PDF não está mais disponível neste celular. Anexe de novo."
        ReportField.RESPONSIBILITY_ACK -> "Confirme que o documento está registrado e corresponde ao serviço."
        ReportField.SCOPE -> "Descreva o objeto e o escopo."
        ReportField.METHODS -> "Descreva os métodos usados."
        ReportField.LIMITATIONS -> "Informe as limitações da vistoria."
        ReportField.SUMMARY -> "Escreva o resumo."
        ReportField.ANALYSIS -> "Escreva a análise."
        ReportField.CONCLUSIONS -> "Escreva as conclusões."
        ReportField.REFERENCES -> "Informe as referências usadas."
        ReportField.CONSULTATION_SOURCE ->
            if (missing) "Informe também a fonte consultada." else "Use até 1.000 caracteres na fonte."
        ReportField.CONSULTATION_DATE ->
            if (missing) "Informe também a data da consulta." else "Escolha uma data de consulta válida."
        ReportField.ATTRIBUTIONS_ACK -> "Confirme sua habilitação e suas atribuições."
        ReportField.STANDARDS_ACK -> "Confirme que revisou as normas aplicáveis."
        ReportField.AUTHOR_ACK -> "Confirme a autoria e a revisão dos dados."
    }
}

// Half of a pair was given, so the other half is asked for right away.
private val asksAtOnce = setOf(ReportField.CONSULTATION_SOURCE, ReportField.CONSULTATION_DATE)

internal fun ReportDraft.problem(input: ReportInput): FieldProblem? {
    pending[input]?.let { return refused(input, it) }
    val issue = issues.firstOrNull { it.field == input.field } ?: return null
    val now = issue.kind == ReportIssueKind.INVALID || issue.field in asksAtOnce
    return FieldProblem(reportIssueText(issue), if (now) ProblemTiming.NOW else ProblemTiming.WHEN_ASKED)
}

private fun refused(input: ReportInput, text: String): FieldProblem = personalProblem(input.style, text)
    ?: FieldProblem(TOO_LONG, ProblemTiming.NOW)

// Shared with Meus dados. Null when the text itself is not the reason.
internal fun personalProblem(style: InputStyle, text: String): FieldProblem? = when (style) {
    InputStyle.CPF -> FieldProblem(
        reportIssueText(ReportIssue(ReportField.CPF, ReportIssueKind.INVALID)),
        if (cpfComplete(text)) ProblemTiming.NOW else ProblemTiming.AFTER_TYPING,
    )
    InputStyle.EMAIL -> FieldProblem(
        reportIssueText(ReportIssue(ReportField.EMAIL, ReportIssueKind.INVALID)), ProblemTiming.AFTER_TYPING,
    )
    InputStyle.PHONE -> FieldProblem(
        reportIssueText(ReportIssue(ReportField.PHONE, ReportIssueKind.INVALID)), ProblemTiming.NOW,
    )
    else -> null
}
