package vault.local

import vault.local.db.LocalProperty

// The same door: street, number and complement, whatever the case, accents,
// punctuation or spacing. The neighborhood is left out because people name
// it differently for one address; a match is only ever a question to the user.
internal fun sameAddress(property: LocalProperty, address: AddressParts): Boolean {
    if (address.street.isBlank() || address.number.isBlank()) return false
    val wanted = listOf(address.street, address.number, address.complement).map(::addressWords)
    if (property.number.isNotBlank()) {
        return wanted == listOf(property.street, property.number, property.complement.orEmpty()).map(::addressWords)
    }
    // Rows older than structured addresses keep only the display line.
    val door = wanted.filter(String::isNotEmpty).joinToString(" ")
    return addressWords(property.address) in setOf(door, "$door ${addressWords(address.neighborhood)}".trim())
}

// Accents go first: a combining accent is not a separator between words.
private fun addressWords(raw: String): String =
    comparableText(comparableText(raw).map { if (it.isLetterOrDigit()) it else ' ' }.joinToString(""))
