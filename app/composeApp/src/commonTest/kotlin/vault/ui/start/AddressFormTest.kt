package vault.ui.start

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import vault.local.AddressParts

class AddressFormTest {
    private val complete = AddressForm("Rua das Flores", "S/N", neighborhood = "Centro")

    @Test
    fun streetNumberAndNeighborhoodAreEnough() {
        assertEquals(emptyList(), complete.invalid())
        assertEquals(
            listOf(AddressField.STREET, AddressField.NUMBER, AddressField.NEIGHBORHOOD),
            AddressForm(complement = "Apto 1", city = "Cuiabá", state = "MT").invalid(),
        )
    }

    @Test
    fun spacesDoNotCountAsAnAnswer() {
        assertEquals(listOf(AddressField.STREET), complete.copy(street = " Ru ").invalid())
        assertEquals(listOf(AddressField.NUMBER), complete.copy(number = "  ").invalid())
        assertEquals(listOf(AddressField.NEIGHBORHOOD), complete.copy(neighborhood = " C ").invalid())
        assertTrue(AddressForm(street = "  ").isBlank)
    }

    @Test
    fun messagesWaitUntilTheFieldWasLeftOrSent() {
        val empty = AddressForm()
        assertEquals(emptyList(), empty.shownProblems())
        assertEquals(listOf(AddressField.STREET), empty.check(AddressField.STREET).shownProblems())
        assertEquals(empty.invalid(), empty.checkAll().shownProblems())
        val fixed = empty.checkAll().with(AddressField.STREET, "Rua Azul")
        assertFalse(AddressField.STREET in fixed.shownProblems())
    }

    @Test
    fun everyFieldIsReadAndWrittenByItsName() {
        val filled = AddressField.entries.fold(AddressForm()) { form, field -> form.with(field, " ${field.name} ") }
        AddressField.entries.forEach { assertEquals(" ${it.name} ", filled[it]) }
        assertEquals(AddressParts("STREET", "NUMBER", "COMPLEMENT", "NEIGHBORHOOD"), filled.parts())
    }
}
