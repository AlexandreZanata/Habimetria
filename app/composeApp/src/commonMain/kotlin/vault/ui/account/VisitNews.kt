package vault.ui.account

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// What was said belongs to one opening of the screen, named by `visit`: a
// recreated screen keeps its name and what was being said, and a new one
// starts by reading again. How a deletion ended is the exception. Nothing
// else remembers it, so it waits for the visit that shows it.
@Stable
internal class VisitNews {
    var news by mutableStateOf<AccountNews?>(null)
    private var visit by mutableStateOf<String?>(null)
    private var seen: AccountNews? = null

    // True when this visit has to read the account.
    fun arrive(visit: String): Boolean {
        if (visit == this.visit) return false
        this.visit = visit
        val current = news
        return current == null || !current.aboutDeletion || current === seen
    }

    fun of(visit: String): AccountNews? = news.takeIf { visit == this.visit }

    fun shown(news: AccountNews) {
        seen = news
    }

    fun reset() {
        news = null
        visit = null
        seen = null
    }
}
