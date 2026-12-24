package vault.local

// One photo per page. index counts only Rooms with photos; empty Rooms are
// listed in the summary and take no page.
internal fun PdfLayoutBuilder.drawRoom(
    room: PdfRoomSection, index: Int, maxPhotoHeight: Double, dimsOf: (String) -> ImageDims?,
) {
    val label = "03.${(index + 1).pdfNumber()} / REGISTRO POR AMBIENTE"
    val title = PdfColumn(pdfBody.x, pdfBody.width - 134)
    val findingsByPhoto = room.findings.groupBy { it.evidenceId }
    for ((photoIndex, photo) in room.photos.withIndex()) {
        val linked = findingsByPhoto[photo.evidenceId].orEmpty() +
            if (photoIndex == 0) findingsByPhoto[null].orEmpty() else emptyList()
        heading(label, room.label, column = title)
        drawObservationBadge(linked.size)
        spaceTo(170.0)
        val ref = evidenceReference(photo.sequence)
        put("FOTO ${(photoIndex + 1).pdfNumber()} DE ${room.photos.size.pdfNumber()}", TextKind.FOOTER, y,
            PdfColumn(pdfRight - 115, 115.0, PdfAlign.RIGHT))
        text("$ref / ${reportShotLabel(photo.category, linked.isNotEmpty()).uppercase()}", TextKind.LABEL, 13.0,
            PdfColumn(pdfBody.x, pdfBody.width - 129))
        val dims = dimsOf(photo.evidenceId) ?: throw LocalValidationException("undecodable photo: ${photo.evidenceId}")
        val panels = linked.map { finding ->
            finding to ("${finding.observationReference()} / ${finding.preset.uppercase()} / $ref" to
                (finding.note?.takeIf { it.isNotBlank() } ?: "Observação registrada sem nota adicional."))
        }
        val blocks = buildList {
            photo.claimLine?.let { add("DADOS DA FOTO $ref" to it) }
            if (photoIndex == 0) add("FOTOS SUGERIDAS PARA O AMBIENTE" to room.suggestedShotsText())
        }
        photo(photo, dims, maxPhotoHeight,
            panels.sumOf { (_, text) -> panelHeight(text.first, text.second) } + blocks.sumOf { smallBlockHeight(it.second) })
        for ((finding, text) in panels) {
            marker(PageItem.Finding(finding))
            panel(text.first, text.second)
        }
        blocks.forEach { (title, content) -> smallBlock(title, content) }
        flush()
    }
}

private fun PdfLayoutBuilder.drawObservationBadge(count: Int) {
    val message = when (count) {
        0 -> "SEM OBSERVAÇÃO"
        else -> "${count.pdfNumber()} ${pdfPlural(count, "OBSERVAÇÃO", "OBSERVAÇÕES")}"
    }
    val width = if (count < 2) 104.0 else 118.0
    val badge = PdfColumn(pdfRight - width, width, PdfAlign.CENTER)
    fill(128.0, 21.0, if (count == 0) PdfTone.SAGE else PdfTone.PINE, badge)
    put(message, TextKind.LABEL, 132.0, badge, if (count == 0) PdfTone.PINE else PdfTone.WHITE)
}

private fun PdfRoomSection.suggestedShotsText(): String = buildList {
    if (missingCategories.isNotEmpty()) {
        add("${pdfPlural(missingCategories.size, "Falta foto de", "Faltam fotos de")}: ${missingCategories.joinToString(", ")}")
    } else if (notApplicableCategories.size < ShotCategory.entries.size) {
        add("Todas as fotos sugeridas foram feitas.")
    }
    if (notApplicableCategories.isNotEmpty()) add("Não tem neste ambiente: ${notApplicableCategories.joinToString(", ")}")
}.joinToString("\n")

internal fun PdfFindingEntry.observationReference(): String =
    if (number > 0) "OBS-${number.pdfNumber()}" else "OBSERVAÇÃO"
