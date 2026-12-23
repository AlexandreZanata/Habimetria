package vault.ui.start

import vault.local.AddressParts

// In the order they are asked.
enum class AddressField { STREET, NUMBER, COMPLEMENT, NEIGHBORHOOD, CITY, STATE }

private const val MIN_STREET = 3
private const val MIN_NEIGHBORHOOD = 2

// The typed address. `checked` holds the fields the user already left or
// tried to send: only those may show a message.
data class AddressForm(
    val street: String = "",
    val number: String = "",
    val complement: String = "",
    val neighborhood: String = "",
    val city: String = "",
    val state: String = "",
    val checked: Set<AddressField> = emptySet(),
) {
    val isBlank: Boolean get() = AddressField.entries.all { this[it].isBlank() }

    operator fun get(field: AddressField): String = when (field) {
        AddressField.STREET -> street
        AddressField.NUMBER -> number
        AddressField.COMPLEMENT -> complement
        AddressField.NEIGHBORHOOD -> neighborhood
        AddressField.CITY -> city
        AddressField.STATE -> state
    }

    fun with(field: AddressField, value: String): AddressForm = when (field) {
        AddressField.STREET -> copy(street = value)
        AddressField.NUMBER -> copy(number = value)
        AddressField.COMPLEMENT -> copy(complement = value)
        AddressField.NEIGHBORHOOD -> copy(neighborhood = value)
        AddressField.CITY -> copy(city = value)
        AddressField.STATE -> copy(state = value)
    }

    // Same limits the repository applies when it stores the Property.
    fun invalid(): List<AddressField> = listOfNotNull(
        AddressField.STREET.takeIf { street.trim().length < MIN_STREET },
        AddressField.NUMBER.takeIf { number.isBlank() },
        AddressField.NEIGHBORHOOD.takeIf { neighborhood.trim().length < MIN_NEIGHBORHOOD },
    )

    fun shownProblems(): List<AddressField> = invalid().filter { it in checked }

    fun check(field: AddressField) = copy(checked = checked + field)

    fun checkAll() = copy(checked = AddressField.entries.toSet())

    fun parts() = AddressParts(street.trim(), number.trim(), complement.trim(), neighborhood.trim())
}
