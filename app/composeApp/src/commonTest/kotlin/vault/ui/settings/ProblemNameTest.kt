package vault.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProblemNameTest {
    @Test
    fun aNameIsNeededAndMustBeNew() {
        assertEquals(SettingsStrings.problemMissing, problemNameError("  ", emptyList()))
        assertEquals(SettingsStrings.problemTaken, problemNameError(" cupim ", listOf("Mancha", "Cupim")))
        assertNull(problemNameError("Cupim", listOf("Mancha")))
    }
}
