package vault.ui.start

import vault.ui.property.entry
import vault.ui.property.exit
import vault.ui.property.technical
import kotlin.test.Test
import kotlin.test.assertEquals

class StartedExitsTest {
    @Test
    fun onlyAnExitStillOpenIsOfferedToContinue() {
        val open = exit("t1", day = 3, sealed = false)
        val cards = listOf(
            entry("t1", day = 1), open, exit("t2", day = 4), entry("t3", day = 5, sealed = false), technical(day = 6, sealed = false),
        )
        assertEquals(listOf(open), startedExits(cards))
    }
}
