package vault.local

import vault.local.db.LocalProperty
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PropertyMatchTest {
    private val stored = LocalProperty("p", "Av. São João, 10 — Centro", "Av. São João", "10", null, "Centro", createdAtDevice = "t")

    @Test
    fun sameDoorWithAnotherSpellingMatches() {
        assertTrue(sameAddress(stored, AddressParts("av sao joao", " 10 ", "", "centro")))
        // Combining accents, as some keyboards and pasted text produce.
        assertTrue(sameAddress(stored, AddressParts("Av Sa\u0303o Joa\u0303o", "10", "", "Bairro Centro")))
    }

    @Test
    fun anotherDoorDoesNotMatch() {
        assertFalse(sameAddress(stored, AddressParts("Av São João", "100")))
        assertFalse(sameAddress(stored, AddressParts("Av São João", "10", "Casa 2")))
        assertFalse(sameAddress(stored, AddressParts("Av São José", "10")))
        // Street and number never merge: "Rua 1, 10" is not "Rua, 1 10".
        assertFalse(sameAddress(stored.copy(street = "Rua 1", number = "10"), AddressParts("Rua", "1", "10")))
    }

    @Test
    fun rowsWithOnlyADisplayLineStillMatch() {
        val legacy = LocalProperty("p", "Rua A, 5, Fundos — Norte", createdAtDevice = "t")
        assertTrue(sameAddress(legacy, AddressParts("Rua A", "5", "Fundos", "Norte")))
        assertTrue(sameAddress(legacy.copy(address = "rua a 5"), AddressParts("Rua A", "5", "", "Norte")))
        assertFalse(sameAddress(legacy, AddressParts("Rua A", "5", "", "Norte")))
    }

    @Test
    fun anUnfinishedAddressMatchesNothing() {
        assertFalse(sameAddress(stored.copy(street = "", number = "", address = ""), AddressParts()))
        assertFalse(sameAddress(stored, AddressParts("Av São João", "")))
    }
}
