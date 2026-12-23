package vault.local

// Text reduced to what a person reads as "the same": case, accents and
// repeated spaces do not count. For comparison only, never stored or shown.
internal fun comparableText(raw: String): String =
    raw.lowercase()
        .filterNot { it.category == CharCategory.NON_SPACING_MARK }
        .map { PLAIN_LETTERS[it] ?: if (it.isWhitespace()) ' ' else it }
        .joinToString("")
        .split(' ').filter(String::isNotEmpty).joinToString(" ")

private val PLAIN_LETTERS: Map<Char, Char> = mapOf(
    "áàâãä" to 'a', "éèêë" to 'e', "íìîï" to 'i', "óòôõö" to 'o', "úùûü" to 'u', "ç" to 'c', "ñ" to 'n',
).flatMap { (accented, plain) -> accented.map { it to plain } }.toMap()
