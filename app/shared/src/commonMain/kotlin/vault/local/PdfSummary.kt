package vault.local

import vault.local.PdfTone.*

internal fun reportSummary(
    model: PdfModel, renderer: PdfTextMetrics, roomStarts: List<Int>, pageOffset: Int,
): List<RenderPage> {
    val layout = PdfLayoutBuilder(renderer, model.reportId)
    val (photographed, empty) = model.rooms.partition { it.photos.isNotEmpty() }
    layout.heading("02 / VISÃO DO CONJUNTO", "Síntese e navegação", model.totalsText())
    layout.gap(17.0)
    layout.field("RESUMO", model.details.context.summary)
    layout.field("PALAVRAS-CHAVE", model.details.context.keywords)
    if (photographed.isNotEmpty()) layout.drawRoomIndex(photographed, roomStarts, pageOffset)
    layout.gap(20.0)
    layout.field(pdfPlural(empty.size, "AMBIENTE SEM FOTO", "AMBIENTES SEM FOTO"), empty.joinToString("; ") { it.emptyRoomText() })
    layout.drawFindingIndex(model.rooms)
    layout.gap(27.0)
    layout.drawShotCategories(model.rooms)
    layout.flush()
    return layout.pages
}

private fun PdfModel.totalsText(): String {
    val photos = rooms.sumOf { it.photos.size }
    val findings = rooms.sumOf { it.findings.size }
    return "${rooms.size} ${pdfPlural(rooms.size, "ambiente", "ambientes")} · $photos ${pdfPlural(photos, "foto", "fotos")} · " +
        "$findings ${pdfPlural(findings, "observação", "observações")}"
}

private fun PdfRoomSection.emptyRoomText(): String =
    if (notApplicableCategories.isEmpty()) label else "$label (não tem: ${notApplicableCategories.joinToString(", ")})"

private fun PdfLayoutBuilder.drawRoomIndex(rooms: List<PdfRoomSection>, starts: List<Int>, offset: Int) {
    val ordinal = PdfColumn(97.0, 27.0)
    val name = PdfColumn(127.0, 184.0)
    val evidence = PdfColumn(323.0, 78.0)
    val findings = PdfColumn(403.0, 48.0, PdfAlign.CENTER)
    val page = PdfColumn(470.0, 52.0, PdfAlign.RIGHT)
    fun rowHeight(room: PdfRoomSection) = maxOf(29.0, lines(room.label, TextKind.BODY, name).size * height(TextKind.BODY) + 10)
    fun header() {
        fill(y, 28.0, PINE)
        put("AMBIENTE", TextKind.LABEL, y + 7, PdfColumn(ordinal.x, 200.0), WHITE)
        put("FOTOS", TextKind.LABEL, y + 7, evidence, WHITE)
        put("OBS.", TextKind.LABEL, y + 7, findings, WHITE)
        put("PÁG.", TextKind.LABEL, y + 7, page, WHITE)
        gap(28.0)
    }
    ensure(28.0 + rowHeight(rooms.first()))
    header()
    rooms.forEachIndexed { index, room ->
        val rowHeight = rowHeight(room)
        val pageBefore = currentNumber
        ensure(rowHeight)
        if (currentNumber != pageBefore) header()
        if (index % 2 == 0) fill(y, rowHeight, PAPER)
        put((index + 1).pdfNumber(), TextKind.SMALL, y + 7, ordinal)
        cell(room.label, TextKind.BODY, y + 5, name)
        val ref = evidenceReference(room.photos.first().sequence)
        val count = room.photos.size
        put(if (count > 1) "$ref +${count - 1}" else ref, TextKind.CAPTION, y + 6, evidence, PINE)
        put(room.findings.size.pdfNumber(), TextKind.CAPTION, y + 6, findings)
        put((starts[index] + offset).pdfNumber(), TextKind.BODY, y + 5, page, PINE)
        gap(rowHeight)
    }
    rule()
}

private fun PdfLayoutBuilder.drawFindingIndex(rooms: List<PdfRoomSection>) {
    val label = PdfColumn(158.0, 288.0)
    val evidence = PdfColumn(453.0, pdfRight - 453, PdfAlign.RIGHT)
    fun rowHeight(finding: PdfFindingEntry) = maxOf(33.0, lines(finding.preset, TextKind.CAPTION, label).size * height(TextKind.CAPTION) + 12)
    val all = rooms.flatMap { it.findings }
    // Said once for the whole Report, not on every photo.
    val note = (if (all.isEmpty()) "Nenhuma observação registrada. " else "") +
        "A ausência de observação não equivale à aprovação do ambiente."
    val noteHeight = lines(note, TextKind.CAPTION).size * height(TextKind.CAPTION) + 10
    subheading("Observações registradas", noteHeight + (all.firstOrNull()?.let(::rowHeight) ?: 0.0))
    text(note, TextKind.CAPTION, 10.0)
    for (finding in all) {
        val rowHeight = rowHeight(finding)
        ensure(rowHeight)
        put(finding.observationReference(), TextKind.LABEL, y + 3)
        cell(finding.evidenceRef, TextKind.LABEL, y + 3, evidence)
        cell(finding.preset, TextKind.CAPTION, y + 3, label)
        gap(rowHeight)
        rule()
    }
}

private fun PdfLayoutBuilder.drawShotCategories(rooms: List<PdfRoomSection>) {
    val shots = ShotCategory.all().map { category ->
        val label = shotCategoryLabel(category)
        val eligible = rooms.filter { label !in it.notApplicableCategories }
        Triple(label, eligible.count { room -> room.photos.any { it.category == category.name } }, eligible.size)
    }
    val note = "Cada categoria conta uma vez por ambiente. O que não existe no ambiente fica fora da conta. " +
        "Ter a foto não indica ausência de problemas."
    ensure(height(TextKind.HEADING) + 93 + lines(note, TextKind.CAPTION).size * height(TextKind.CAPTION))
    put("${shots.sumOf { it.second }} de ${shots.sumOf { it.third }} fotos sugeridas", TextKind.SMALL, y + 4, pdfBody.copy(align = PdfAlign.RIGHT))
    text("Fotos sugeridas por categoria", TextKind.HEADING, 13.0)
    val gutter = 6.0
    val width = (pdfBody.width - (shots.size - 1) * gutter) / shots.size
    shots.forEachIndexed { i, (label, captured, eligible) ->
        val card = PdfColumn(pdfBody.x + i * (width + gutter), width, PdfAlign.CENTER)
        fill(y, 63.0, if (captured > 0) SAGE else PAPER, card)
        put(label, TextKind.FOOTER, y + 9, card, if (captured > 0) PINE else MUTED)
        put("$captured / $eligible", TextKind.VALUE, y + 27, card, if (captured > 0) PINE else INK)
    }
    gap(80.0)
    text(note, TextKind.CAPTION)
}
