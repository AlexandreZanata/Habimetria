package vault.local

import vault.local.PdfTone.*

private const val ADDRESS_TOP = 410.0
private const val ADDRESS_HEIGHT = 118.0
private const val FACT_TOP = 680.0
private const val FACT_HEIGHT = 60.0
// Section 01 prints these fields in full and may take more than one page, each
// one under its own section label.
private const val FULL_TEXT_PLACE = "seção 01"

internal fun reportCover(model: PdfModel, renderer: PdfTextMetrics): RenderPage {
    val cover = PdfLayoutBuilder(renderer, model.reportId)
    cover.marker(PageItem.Fill(PdfRect(0.0, 0.0, PDF_PAGE_WIDTH_PT, PDF_PAGE_HEIGHT_PT), PAPER))
    cover.put("REGISTRO DAS CONDIÇÕES APARENTES", TextKind.LABEL, 175.0)
    val title = if (model.details.profile == "technical") "Relatório técnico" else "Relatório"
    cover.put(title, TextKind.COVER_TITLE, 190.0)
    cover.put("de vistoria", TextKind.COVER_TITLE, 239.0)
    cover.put(model.inspectionLabel, TextKind.VALUE, 312.0)

    val property = PdfColumn(pdfBody.x, 196.0)
    cover.put("IMÓVEL", TextKind.LABEL, 390.0, property, MUTED)
    val size = listOf(TextKind.ADDRESS, TextKind.BODY, TextKind.CAPTION)
        .firstOrNull { cover.fits(model.fullAddress, it, property, ADDRESS_HEIGHT) }
    cover.cell(if (size == null) "Endereço completo na $FULL_TEXT_PLACE" else model.fullAddress,
        size ?: TextKind.ADDRESS, ADDRESS_TOP, property, INK)
    cover.fill(533.0, 21.0, PINE, property.copy(width = 168.0))
    cover.put("VISTORIA LACRADA NO DISPOSITIVO", TextKind.LABEL, 537.0,
        property.copy(x = property.x + 9, width = 152.0), WHITE)
    cover.markerAll(coverBuilding())

    cover.rule(578.0, PINE)
    cover.drawTotals(model)
    model.coverFacts().forEachIndexed { index, (label, values) ->
        val column = PdfColumn(pdfBody.x + index * 151, 135.0)
        cover.put(label, TextKind.LABEL, 663.0, column, MUTED)
        val value = values.firstOrNull { cover.fits(it, TextKind.CAPTION, column, FACT_HEIGHT) } ?: "Texto completo na $FULL_TEXT_PLACE"
        cover.cell(value, TextKind.CAPTION, FACT_TOP, column)
    }
    cover.cell("Data, hora e localização são informadas pelo dispositivo ou pelo responsável.\nO compartilhamento não registra concordância.",
        TextKind.CAPTION, 746.0)
    cover.flush()
    return cover.pages.single().copy(outlineTitle = "$title de vistoria", isCover = true)
}

private fun PdfLayoutBuilder.fits(text: String, kind: TextKind, column: PdfColumn, available: Double): Boolean =
    lines(text, kind, column).size * height(kind) <= available

private fun PdfLayoutBuilder.drawTotals(model: PdfModel) {
    val photos = model.rooms.sumOf { it.photos.size }
    val findings = model.rooms.sumOf { it.findings.size }
    val totals = listOf(
        model.rooms.size to pdfPlural(model.rooms.size, "ambiente", "ambientes"),
        photos to pdfPlural(photos, "foto", "fotos"),
        findings to pdfPlural(findings, "observação", "observações"),
    )
    totals.forEachIndexed { index, (count, label) ->
        val column = PdfColumn(pdfBody.x + index * 151, 135.0)
        if (index != 0) marker(pdfLine(column.x - 20, 596.0, column.x - 20, 643.0, RULE))
        put(count.pdfNumber(), TextKind.COUNTER, 590.0, column)
        put(label, TextKind.CAPTION, 630.0, column, MUTED)
    }
}

// Label and its values from the most to the least complete. When, by whom and
// for whom; only what was informed. Without a declared date, the seal date.
private fun PdfModel.coverFacts(): List<Pair<String, List<String>>> = buildList {
    val declared = details.context.inspectionDate
    if (declared.isBlank()) add("LACRE NO DISPOSITIVO" to listOf(formatSealedAtDevice(sealedAtDevice)))
    else add("DATA DA VISTORIA" to listOf(formatIsoDate(declared) ?: declared))
    // An exit inherits the organization, not the person: alone, it is no author.
    val author = listOf(details.authorName, details.authorTitle).filter { it.isNotBlank() }
    val organization = listOf(details.context.organization).filter { it.isNotBlank() }
    if (author.isNotEmpty()) add("RESPONSÁVEL DECLARADO" to listOf((author + organization).joinToString("\n"), author.first()))
    else if (organization.isNotEmpty()) add("ORGANIZAÇÃO" to organization)
    if (details.participants.isNotBlank()) add("PARTICIPANTES" to listOf(details.participants))
}

private fun coverBuilding(): List<PageItem> = buildList {
    fun edges(vararg points: Pair<Int, Int>, tone: PdfTone = PINE) {
        add(PageItem.Path(points.map { (x, y) -> PdfPoint(x.toDouble(), y.toDouble()) }, tone, 0.65))
    }
    add(PageItem.Path(listOf(PdfPoint(306.0, 423.0), PdfPoint(376.0, 388.0),
        PdfPoint(519.0, 388.0), PdfPoint(448.0, 423.0)), SAGE))
    edges(288 to 554, 538 to 554)
    edges(306 to 554, 306 to 423, 376 to 388, 519 to 388, 519 to 520, 448 to 554, 448 to 423, 306 to 423)
    edges(448 to 423, 519 to 388)
    edges(306 to 489, 448 to 489, 519 to 454)
    edges(328 to 554, 328 to 506, 364 to 506, 364 to 554)
    edges(356 to 530, 356 to 535)
    edges(380 to 506, 425 to 506, 425 to 534, 380 to 534, 380 to 506)
    edges(402 to 506, 402 to 534, tone = RULE)
    edges(324 to 474, 324 to 440, 425 to 440, 425 to 474)
    for (x in listOf(349, 374, 400)) edges(x to 440, x to 474, tone = RULE)
    edges(315 to 489, 315 to 474, 433 to 474, 433 to 489)
    edges(315 to 481, 433 to 481)
    for (x in listOf(355, 394)) edges(x to 474, x to 489)
    edges(465 to 469, 465 to 428, 502 to 410, 502 to 450, 465 to 469)
    edges(465 to 532, 465 to 495, 502 to 477, 502 to 514, 465 to 532)
    edges(483 to 420, 483 to 460, tone = RULE)
    edges(483 to 486, 483 to 523, tone = RULE)
}
