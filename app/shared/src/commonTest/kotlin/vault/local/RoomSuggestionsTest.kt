package vault.local

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoomSuggestionsTest {
    @Test
    fun defaultsAreOfferedWithoutBeingStoredAndTheUserListReplacesThem() = runTest {
        withStartSession { session ->
            assertEquals(defaultRoomSuggestions, session.roomPresets.roomSuggestions())
            assertTrue(session.roomPresets.list().isEmpty())
            val own = session.roomPresets.add("Ateliê")
            assertEquals(listOf("Ateliê"), session.roomPresets.roomSuggestions())
            session.roomPresets.delete(own.id)
            assertEquals(defaultRoomSuggestions, session.roomPresets.roomSuggestions())
        }
    }

    @Test
    fun nextLabelContinuesTheNumbering() {
        assertEquals("Quarto 1", nextRoomLabel(" Quarto 1 ", listOf("Sala")))
        assertEquals("Quarto 2", nextRoomLabel("Quarto 1", listOf("Quarto 1")))
        assertEquals("Quarto 3", nextRoomLabel("Quarto 1", listOf("Quarto 1", "Quarto 2", "Quarto 4")))
        assertEquals("Banheiro 2", nextRoomLabel("Banheiro", listOf("Banheiro")))
        assertEquals("Banheiro 3", nextRoomLabel("Banheiro", listOf("Banheiro", "banheiro 2")))
        assertEquals("Sala 10", nextRoomLabel("Sala 9", listOf("Sala 9")))
        // A bare number is a name, not a counter.
        assertEquals("101 2", nextRoomLabel("101", listOf("101")))
    }

    @Test
    fun caseAccentsAndSpacingCountAsTheSameName() {
        assertEquals("Área de serviço 2", nextRoomLabel("Área de serviço", listOf("area  de SERVICO")))
        assertEquals("Quarto 2", nextRoomLabel("Quarto 1", listOf("QUARTO  1")))
    }

    @Test
    fun aNumberedLabelStaysWithinTheLimit() {
        val longest = "x".repeat(MAX_ROOM_LABEL)
        val next = nextRoomLabel(longest, listOf(longest))
        assertEquals(MAX_ROOM_LABEL, next.length)
        assertTrue(next.endsWith(" 2"))
        assertTrue(nextRoomLabel(longest, listOf(longest, next)).endsWith(" 3"))
    }
}
