package vault.ui.settings

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import vault.local.RoomPreset
import vault.local.RoomPresetRepository
import vault.local.defaultRoomSuggestions

// The names offered when an Inspection starts. Until the user changes
// something they are the built-in ones, which are stored nowhere.
internal class RoomSuggestionList(val names: List<String>, val own: Boolean) {
    // Going back to the original list only means something after a change.
    val changed: Boolean get() = own && names != defaultRoomSuggestions
}

internal suspend fun RoomPresetRepository.suggestionList(): RoomSuggestionList {
    val own = list().map { it.label }
    return if (own.isEmpty()) RoomSuggestionList(defaultRoomSuggestions, own = false) else RoomSuggestionList(own, own = true)
}

// The stored list replaces the built-in one as soon as it has one name, so
// the first change copies all of them. Leaving the screen does not stop the
// copy halfway, and a new try after a failure adds only what is missing.
private suspend fun RoomPresetRepository.ownList(copy: Boolean): List<RoomPreset> {
    if (!copy) return list()
    withContext(NonCancellable) {
        val stored = list()
        defaultRoomSuggestions
            .filter { name -> stored.none { it.label.equals(name, ignoreCase = true) } }
            .forEach { add(it) }
    }
    return list()
}

private fun List<RoomPreset>.named(name: String): RoomPreset? = firstOrNull { it.label == name }

internal suspend fun RoomPresetRepository.addSuggestion(from: RoomSuggestionList, name: String) {
    ownList(copy = !from.own)
    add(name)
}

internal suspend fun RoomPresetRepository.renameSuggestion(from: RoomSuggestionList, name: String, newName: String) {
    val preset = ownList(copy = !from.own).named(name) ?: return
    if (name != newName) rename(preset.id, newName)
}

internal suspend fun RoomPresetRepository.removeSuggestion(from: RoomSuggestionList, name: String) {
    ownList(copy = !from.own).named(name)?.let { delete(it.id) }
}

// Undo of a removal, in the same position. The repository only appends,
// so the names that came after it are appended again behind it. An empty
// list means the original names came back meanwhile, this one included.
internal suspend fun RoomPresetRepository.putBackSuggestion(before: RoomSuggestionList, name: String) {
    val now = list()
    if (now.isEmpty() || now.named(name) != null) return
    add(name)
    val after = before.names.drop(before.names.indexOf(name) + 1)
    val stored = list()
    after.mapNotNull(stored::named).forEach { preset ->
        delete(preset.id)
        add(preset.label)
    }
}

// With nothing stored, the built-in names are offered again.
internal suspend fun RoomPresetRepository.restoreOriginalSuggestions() = list().forEach { delete(it.id) }
