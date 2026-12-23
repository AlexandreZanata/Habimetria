package vault.local

// Labelled values and subheadings. Each one reserves room for the content
// that follows, so no label or heading ends a page alone.
private const val FIELD_BLOCK_HEIGHT = 110.0

internal fun PdfLayoutBuilder.subheading(title: String, following: Double = FIELD_BLOCK_HEIGHT, gapAfter: Double = 6.0) {
    ensure(lines(title, TextKind.HEADING).size * height(TextKind.HEADING) + gapAfter + following)
    text(title, TextKind.HEADING, gapAfter)
}

internal fun PdfLayoutBuilder.field(label: String, value: String) {
    if (value.isBlank()) return
    ensure(height(TextKind.LABEL) + 5 + minOf(lines(value, TextKind.BODY).size, 2) * height(TextKind.BODY))
    text(label, TextKind.LABEL, 5.0)
    text(value, gapAfter = 15.0)
}

// Two short values side by side; anything longer uses the full width.
internal fun PdfLayoutBuilder.fields(left: Pair<String, String>, right: Pair<String, String>) {
    val first = PdfColumn(pdfBody.x, 217.0)
    val second = PdfColumn(322.0, pdfRight - 322)
    val leftLines = lines(left.second, TextKind.BODY, first)
    val rightLines = lines(right.second, TextKind.BODY, second)
    val lineCount = maxOf(leftLines.size, rightLines.size)
    if (left.second.isBlank() || right.second.isBlank() || lineCount > 4) {
        field(left.first, left.second)
        field(right.first, right.second)
        return
    }
    val block = 19.0 + height(TextKind.BODY) * lineCount + 15
    ensure(block)
    put(left.first, TextKind.LABEL, y, first, PdfTone.MUTED)
    put(right.first, TextKind.LABEL, y, second, PdfTone.MUTED)
    cell(left.second, TextKind.BODY, y + 19, first)
    cell(right.second, TextKind.BODY, y + 19, second)
    gap(block)
}
