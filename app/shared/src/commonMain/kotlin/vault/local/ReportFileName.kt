package vault.local

private const val MAX_FILE_NAME_CHARS = 120
// File systems limit the name in bytes, and an accented letter takes two.
private const val MAX_FILE_NAME_BYTES = 240

// Name of the shared copy, for people. The stored Report keeps its id, and
// the bytes and digest are the same. Only the address is ever shortened.
fun reportFileName(
    kind: String,
    propertyLabel: String,
    sealedAtDevice: String,
    version: Int,
    extension: String,
): String {
    val title = inspectionTitle(kind)
    val suffix = "." + extension.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
    fun name(label: String) = listOf(title, label, printedDate(sealedAtDevice), if (version > 1) "v$version" else "")
        .filter { it.isNotEmpty() }.joinToString(" - ") + suffix
    var label = fileNameText(propertyLabel)
    while (label.isNotEmpty() && name(label).let { it.length > MAX_FILE_NAME_CHARS || it.encodeToByteArray().size > MAX_FILE_NAME_BYTES }) {
        // Never leave half of a surrogate pair or a loose separator behind.
        label = label.dropLast(1).trimEnd { it.isHighSurrogate() || it in " .-" }
    }
    return name(label)
}

internal fun inspectionTitle(kind: String): String = when (kind) {
    KIND_TECHNICAL -> "Vistoria técnica"
    KIND_EXIT -> "Vistoria de saída"
    else -> "Vistoria de entrada"
}

// The same calendar day the PDF prints, which is the device's, not UTC's.
internal fun printedDate(sealedAtDevice: String): String {
    val printed = formatSealedAtDevice(sealedAtDevice).take(10).split('/')
    val day = if (printed.size == 3) printed.reversed().joinToString("-") else sealedAtDevice.take(10)
    return day.takeIf(::validReportDate).orEmpty()
}

// Accents stay. Characters Windows, Android or iOS refuse, commas and
// invisible controls go; a slash becomes a hyphen to keep "12/B" readable.
internal fun fileNameText(raw: String, refused: String = "$REFUSED_CHARS,"): String = buildString {
    for (ch in raw) when {
        ch == '/' || ch == '\\' -> append('-')
        ch in refused || ch.isWhitespace() || ch.category in INVISIBLE -> append(' ')
        else -> append(ch)
    }
}.split(' ').filter { it.isNotEmpty() }.joinToString(" ").trim(' ', '.', '-')

internal const val REFUSED_CHARS = "<>:\"|?*"
private val INVISIBLE = setOf(CharCategory.CONTROL, CharCategory.FORMAT)
