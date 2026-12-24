package vault.ui.start

import vault.local.nextRoomLabel

// One button per suggestion, always with the next name still free: after
// "Quarto 1" is added, its button offers "Quarto 2". Names the user's own
// list already offers are not repeated.
internal fun roomOffers(suggestions: List<String>, rooms: List<String>): List<String> =
    suggestions.map { nextRoomLabel(it, rooms) }.distinctBy(String::lowercase)
