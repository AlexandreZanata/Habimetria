package vault.local

// Layout identity printed in the Report. No verifier reads it: older Reports
// keep their bytes and are checked by digest and receipt.
internal const val PDF_LAYOUT_VERSION = "local-pdf/v6"

internal fun PdfModel.drawIntegrity(layout: PdfLayoutBuilder, section: Int) = with(layout) {
    heading("${section.pdfNumber()} / DETALHES TÉCNICOS", "Integridade e autoria",
        "Referências dos arquivos que compõem o registro.")
    spaceTo(208.0)
    val identity = PdfColumn(213.0, pdfRight - 227)
    val qr = qrContent(reportId, manifestSha256)
    fill(y, 119.0, PdfTone.PAPER)
    marker(PageItem.Qr(qr, PdfRect(pdfBody.x + 12, y + 11, 96.0, 96.0)))
    put("IDENTIDADE DO RELATÓRIO", TextKind.LABEL, y + 11, identity)
    cell(reportId, TextKind.CAPTION, y + 29, identity)
    put("SHA-256 DO MANIFESTO", TextKind.LABEL, y + 51, identity)
    cell(manifestSha256.chunked(32).joinToString("\n"), TextKind.CAPTION, y + 65, identity)
    put("QR de identificação. A integridade do PDF é verificada pelo recibo.", TextKind.FOOTER, y + 96, identity)
    gap(135.0)

    text("As fotos originais e o manifesto estão nos arquivos para conferência (ZIP). O código SHA-256 deste PDF fica no recibo, em arquivo separado.",
        TextKind.CAPTION)
    text("Os códigos SHA-256 identificam arquivos. A assinatura local identifica a instalação. A cena, a identidade civil e a concordância das partes não são certificadas.",
        TextKind.CAPTION, 14.0)
    val photos = rooms.flatMap { it.photos }.associateBy { it.evidenceId }
    for ((label, hex) in appendixHashes) {
        marker(PageItem.HashRow(label, hex))
        if (label == "manifest") continue // Digest already printed in the identity panel.
        val id = label.removePrefix("evidence ")
        val photo = photos[id]
        ensure(height(TextKind.LABEL) + 2 * height(TextKind.SMALL) + 8)
        text(if (photo == null) label else "${evidenceReference(photo.sequence)} / $id", TextKind.LABEL, 2.0)
        text(hex, TextKind.SMALL, 2.0)
        photo?.fileLine?.let { text(it, TextKind.SMALL, 2.0) }
        gap(5.0)
        rule()
        gap(4.0)
    }
    details.responsibilityDocument?.let {
        val label = "DOCUMENTO DE RESPONSABILIDADE / ${it.name}"
        ensure(lines(label, TextKind.LABEL).size * height(TextKind.LABEL) + 2 + height(TextKind.SMALL))
        text(label, TextKind.LABEL, 2.0)
        text(it.sha256, TextKind.SMALL, 7.0)
        rule()
        gap(4.0)
    }
    gap(10.0)
    panel("ESTADO DO REGISTRO", listOf(
        "Lacre no dispositivo: ${formatSealedAtDevice(sealedAtDevice)}, hora informada pelo dispositivo",
        "Valor gravado no manifesto (UTC): $sealedAtDevice",
        "Vistoria: $inspectionId",
        "Manifesto: $manifestId",
        "Chave da instalação: $signerKeyId",
        "Identidade civil não verificada. Declarações posteriores acompanham o ZIP.",
        "Layout $PDF_LAYOUT_VERSION · fotos em tamanho ${if (details.photoLayout == "detail") "ampliado" else "padrão"} · imagens até 1600 px",
    ).joinToString("\n"), PdfTone.PAPER, accent = false)
    flush()
}
