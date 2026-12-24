package vault.ui.start

import vault.local.db.LocalProperty

// Every typed word must appear in the name or in the address, whatever the
// case, accents or punctuation: "flores 42" finds "Rua das Flores, 42".
internal fun filterProperties(properties: List<LocalProperty>, query: String): List<LocalProperty> {
    val words = searchable(query).split(' ').filter(String::isNotEmpty)
    if (words.isEmpty()) return properties
    return properties.filter { property ->
        val text = searchable("${property.nickname} ${property.address}")
        words.all { it in text }
    }
}

private fun searchable(raw: String): String = raw.lowercase().map { letter ->
    when (letter) {
        in "áàâã" -> 'a'
        in "éê" -> 'e'
        'í' -> 'i'
        in "óôõ" -> 'o'
        in "úü" -> 'u'
        'ç' -> 'c'
        else -> if (letter.isLetterOrDigit()) letter else ' '
    }
}.joinToString("")
