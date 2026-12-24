package vault.ui.property

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OccurrenceDraftTest {
    @Test
    fun theTypedTextComesBackUnchanged() {
        listOf(
            OccurrenceDraft("Vazamento na pia", "Começou ontem.\n\nPinga à noite."),
            OccurrenceDraft("Só o título"),
            OccurrenceDraft(details = "Só os detalhes\ncom duas linhas"),
            OccurrenceDraft(),
        ).forEach { assertEquals(it, OccurrenceDraft.decoded(it.encoded())) }
    }

    @Test
    fun spacesAloneAreNotADraft() {
        assertTrue(OccurrenceDraft("  ", "\n").isBlank)
        assertTrue(OccurrenceDraft.decoded("").isBlank)
    }
}
