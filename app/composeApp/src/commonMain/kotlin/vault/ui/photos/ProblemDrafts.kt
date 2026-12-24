package vault.ui.photos

// A note typed in the problem sheet and not saved yet. One swipe closes
// the sheet, so the text waits here, in memory only, until the same
// problem is opened again. Main thread only.
internal class ProblemDrafts {
    data class Draft(val code: String?, val note: String)

    private val drafts = mutableMapOf<String, Draft>()

    // A type alone is one tap away; only text is worth bringing back.
    fun closed(id: String, code: String?, note: String, storedNote: String) {
        if (note.isBlank() || note == storedNote) forget(id) else drafts[id] = Draft(code, note)
    }

    fun of(id: String): Draft? = drafts[id]

    fun forget(id: String) {
        drafts.remove(id)
    }
}

internal val problemDrafts = ProblemDrafts()
