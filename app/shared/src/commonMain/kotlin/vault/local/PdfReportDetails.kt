package vault.local

internal fun PdfModel.drawReportDetails(layout: PdfLayoutBuilder) = with(layout) {
    heading("01 / IDENTIFICAÇÃO", "Imóvel, autoria e escopo",
        "Contexto do registro e limites da documentação apresentada.")
    spaceTo(205.0)
    rule(tone = PdfTone.PINE)
    gap(17.0)
    field("ENDEREÇO DO IMÓVEL", address)
    fields("MUNICÍPIO / UF" to municipality, "REFERÊNCIA DO CONTRATO" to details.context.contractReference)

    gap(10.0)
    ensure(155.0)
    rule()
    gap(15.0)
    subheading("Autoria declarada")
    val author = listOf(details.authorName, details.authorTitle, details.authorRole)
        .filter { it.isNotBlank() }.joinToString("\n")
    fields("RESPONSÁVEL DECLARADO" to author, "PARTICIPANTES / CONTRATANTE" to details.participants)
    field("ORGANIZAÇÃO", details.context.organization)
    details.identification?.let {
        if (it.cpf.isNotBlank()) field("CPF DECLARADO", it.displayedCpf())
        fields("E-MAIL DECLARADO" to it.email, "TELEFONE DECLARADO" to it.phone)
    }
    text(when {
        details.authorName.isBlank() -> "O nome do responsável não foi informado."
        // The rental form asks only for the review of the data.
        details.authorAcknowledged && details.profile != "technical" ->
            "O responsável confirmou que revisou os dados antes do lacre no dispositivo."
        details.authorAcknowledged -> "O responsável confirmou a autoria e revisou os dados antes do lacre no dispositivo."
        else -> "O responsável foi informado, sem confirmação de autoria."
    }, TextKind.SMALL, 12.0)
    if (details.profile == "technical") details.drawProfessionalIdentity(this)

    gap(14.0)
    subheading("Finalidade e método")
    text("Fotos organizadas por ambiente, com as observações ligadas a cada foto.", gapAfter = 12.0)
    field("FINALIDADE DECLARADA", details.purpose)
    field("OBJETO E ESCOPO", details.scope)
    field("MÉTODOS E PROCEDIMENTOS", details.methods)
    field("DOCUMENTOS EXAMINADOS", details.context.documentsReviewed)
    gap(10.0)
    panel("LIMITES DO REGISTRO", details.limitations.ifBlank {
        "O relatório mostra condições aparentes, visíveis nas fotos feitas em cada ambiente."
    }, PdfTone.PAPER, accent = false)
    methodology.forEach { text(it, TextKind.SMALL, 2.0) }
    flush()
}

private fun ReportDetails.drawProfessionalIdentity(layout: PdfLayoutBuilder) = with(layout) {
    fields("REGISTRO DECLARADO" to "$council/$councilState · $registration",
        "RESPONSABILIDADE DECLARADA" to "$responsibilityType · $responsibilityReference")
    val reviewed = professionalReview.attributionsAcknowledged && professionalReview.registeredResponsibilityAcknowledged &&
        professionalReview.standardsApplicabilityAcknowledged
    text((if (reviewed) "O responsável declarou suas atribuições, o registro da responsabilidade e as referências usadas."
        else "Esta vistoria não traz declarações específicas sobre atribuições, registro e referências.") +
        " O aplicativo não consulta conselhos nem certifica conformidade com normas.", TextKind.SMALL, 12.0)
    if (professionalReview.consultationSource.isNotBlank()) {
        val date = professionalReview.consultationDate
        field("CONSULTA DECLARADA", "${professionalReview.consultationSource} · ${formatIsoDate(date) ?: date}")
    }
    responsibilityDocument?.let {
        field("DOCUMENTO DE RESPONSABILIDADE ANEXADO", it.name)
        text("O original acompanha os arquivos para conferência (ZIP). O aplicativo não verifica assinatura externa, registro nem quitação.",
            TextKind.SMALL)
    }
}

// Returns false when nothing was declared, so the next section takes the number.
internal fun ReportDetails.drawReportConclusions(layout: PdfLayoutBuilder, section: Int): Boolean {
    val sections = listOf("ANÁLISE" to analysis, "CONCLUSÕES" to conclusions, "RECOMENDAÇÕES" to recommendations,
        "REFERÊNCIAS" to context.references, "NORMAS E REFERÊNCIAS DECLARADAS" to standards)
        .filter { it.second.isNotBlank() }
    if (sections.isEmpty()) return false
    layout.heading("${section.pdfNumber()} / DECLARAÇÕES", "Análise e conclusões")
    layout.gap(12.0)
    sections.forEach { (title, content) -> layout.field(title, content) }
    layout.flush()
    return true
}
