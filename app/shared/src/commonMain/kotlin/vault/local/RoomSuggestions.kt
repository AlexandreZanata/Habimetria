package vault.local

// Offered as taps, never preselected and never written by themselves: the
// user still chooses and names every Room.
val defaultRoomSuggestions: List<String> =
    listOf("Sala", "Cozinha", "Quarto 1", "Banheiro", "Área de serviço", "Varanda", "Garagem")

// The user's own list replaces the built-in one as soon as it has an item.
suspend fun RoomPresetRepository.roomSuggestions(): List<String> =
    list().map { it.label }.ifEmpty { defaultRoomSuggestions }

private val NUMBERED_LABEL = Regex("(.*\\S)\\s+(\\d{1,4})")

// Next free label for one more Room of the same type: the base itself, then
// "Quarto 1" -> "Quarto 2" and "Banheiro" -> "Banheiro 2".
fun nextRoomLabel(base: String, existing: List<String>): String {
    val taken = existing.map(::comparableText).toSet()
    val clean = base.trim()
    if (comparableText(clean) !in taken) return clean
    val numbered = NUMBERED_LABEL.matchEntire(clean)
    val stem = numbered?.groupValues?.get(1) ?: clean
    val first = (numbered?.groupValues?.get(2)?.toInt() ?: 1) + 1
    return generateSequence(first) { it + 1 }
        .map { number -> stem.take(MAX_ROOM_LABEL - 1 - number.toString().length).trimEnd() + " $number" }
        .first { comparableText(it) !in taken }
}
