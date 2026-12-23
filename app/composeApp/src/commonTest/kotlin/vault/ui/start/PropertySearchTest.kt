package vault.ui.start

import kotlin.test.Test
import kotlin.test.assertEquals
import vault.local.db.LocalProperty

class PropertySearchTest {
    private val flores = LocalProperty(id = "1", address = "Rua das Flores, 42, Apto 101 — Centro", createdAtDevice = "")
    private val beach = LocalProperty(id = "2", address = "Avenida São João, 7 — Praia", nickname = "Casa da Vó", createdAtDevice = "")
    private val all = listOf(flores, beach)

    @Test
    fun wordsMatchInAnyOrderWithoutAccentsOrPunctuation() {
        assertEquals(listOf(flores), filterProperties(all, "42 flores"))
        assertEquals(listOf(beach), filterProperties(all, "sao joao"))
        assertEquals(listOf(beach), filterProperties(all, "VÓ"))
        assertEquals(emptyList(), filterProperties(all, "flores praia"))
    }

    @Test
    fun anEmptySearchShowsEverything() {
        assertEquals(all, filterProperties(all, "  , "))
    }
}
