package vault.ui.home

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vault.local.MissingPhoto
import kotlin.test.Test
import kotlin.test.assertEquals

class StillMissingTest {
    private val photos = listOf(MissingPhoto("ev_1", "insp_a"), MissingPhoto("ev_2", "insp_b"), MissingPhoto("ev_3", "insp_b"))

    @Test
    fun inspectionsAlreadySolvedAreLeftOut() {
        assertEquals(listOf("insp_a", "insp_b"), still(mapOf("insp_a" to listOf("ev_1"), "insp_b" to listOf("ev_2", "ev_9"))))
        // The first photo was deleted and only one of the others remains.
        assertEquals(listOf("insp_b"), still(mapOf("insp_a" to listOf("ev_8"), "insp_b" to listOf("ev_3"))))
        assertEquals(emptyList(), still(emptyMap()))
    }

    // Nothing here suspends, so the answer is there when launch returns.
    private fun still(stored: Map<String, List<String>>): List<String> {
        var answer: List<String>? = null
        CoroutineScope(Dispatchers.Unconfined).launch { answer = stillMissing(photos) { stored[it].orEmpty() } }
        return checkNotNull(answer)
    }
}
