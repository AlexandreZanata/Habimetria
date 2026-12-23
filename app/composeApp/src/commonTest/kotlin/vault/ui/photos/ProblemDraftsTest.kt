package vault.ui.photos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProblemDraftsTest {
    private val drafts = ProblemDrafts()

    @Test
    fun aNoteClosedByAccidentReturnsToItsOwnProblemOnly() {
        drafts.closed("ev1", "MOLD", "perto da janela", storedNote = "")
        assertEquals(ProblemDrafts.Draft("MOLD", "perto da janela"), drafts.of("ev1"))
        assertNull(drafts.of("ev2"))
        drafts.forget("ev1")
        assertNull(drafts.of("ev1"))
    }

    @Test
    fun nothingIsKeptWithoutNewText() {
        drafts.closed("ev1", "MOLD", " ", storedNote = "")
        assertNull(drafts.of("ev1"))
        drafts.closed("find1", "MOLD", "igual", storedNote = "igual")
        assertNull(drafts.of("find1"))
    }

    @Test
    fun erasingTheTextAlsoErasesWhatWasKept() {
        drafts.closed("ev1", null, "risco", storedNote = "")
        drafts.closed("ev1", null, "", storedNote = "")
        assertNull(drafts.of("ev1"))
    }
}
