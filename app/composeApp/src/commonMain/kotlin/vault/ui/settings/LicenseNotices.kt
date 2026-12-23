package vault.ui.settings

// One library or font: its name and the text its licence asks to show.
internal data class LicenseNotice(val title: String, val paragraphs: List<String>)

// Reads files/licenses.txt: blocks separated by a line with only "---",
// the first line of each block being its title and blank lines separating
// paragraphs. Wording and line breaks stay exactly as in the file.
internal fun parseLicenseNotices(text: String): List<LicenseNotice> {
    val blocks = mutableListOf(mutableListOf<String>())
    text.lineSequence().forEach { raw ->
        val line = raw.trimEnd()
        if (line == "---") blocks += mutableListOf<String>() else blocks.last() += line
    }
    return blocks.mapNotNull { lines ->
        val filled = lines.dropWhile(String::isEmpty)
        val title = filled.firstOrNull() ?: return@mapNotNull null
        LicenseNotice(title.trim(), paragraphs(filled.drop(1)))
    }
}

private fun paragraphs(lines: List<String>): List<String> {
    val found = mutableListOf(mutableListOf<String>())
    lines.forEach { line -> if (line.isEmpty()) found += mutableListOf<String>() else found.last() += line }
    return found.filter { it.isNotEmpty() }.map { it.joinToString("\n") }
}
