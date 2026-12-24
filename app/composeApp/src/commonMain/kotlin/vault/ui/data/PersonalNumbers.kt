package vault.ui.data

private const val CPF_LENGTH = 11
private const val CPF_VISIBLE = 2
private const val LANDLINE_LENGTH = 10
private const val MOBILE_LENGTH = 11

private const val CPF_PATTERN = "###.###.###-##"
private const val LANDLINE_PATTERN = "(##) ####-####"
private const val MOBILE_PATTERN = "(##) #####-####"

private val formattedPhone = Regex("""\(\d{2}\) \d{4,5}-\d{4}""")

// While typing, a CPF is only its digits. A complete one is stored with
// the usual punctuation, because the PDF prints the stored text.
internal fun cpfDigits(text: String): String = text.filter { it in '0'..'9' }.take(CPF_LENGTH)

internal fun cpfComplete(text: String): Boolean = cpfDigits(text).length == CPF_LENGTH

internal fun cpfToStore(text: String): String {
    val digits = cpfDigits(text)
    return if (digits.length == CPF_LENGTH) DigitMask(CPF_PATTERN).format(digits) else digits
}

internal fun cpfMask(concealed: Boolean) = DigitMask(CPF_PATTERN, hidden = if (concealed) CPF_LENGTH - CPF_VISIBLE else 0)

// Brazilian numbers get their punctuation. Anything else, such as a number
// from another country, stays exactly as typed.
internal fun phoneToStore(text: String): String = phoneMask(text)?.format(text) ?: text

internal fun phoneToType(stored: String): String =
    if (formattedPhone.matches(stored)) stored.filter { it in '0'..'9' } else stored

internal fun phoneMask(text: String): DigitMask? = when {
    text.any { it !in '0'..'9' } -> null
    text.length == LANDLINE_LENGTH -> DigitMask(LANDLINE_PATTERN)
    text.length == MOBILE_LENGTH -> DigitMask(MOBILE_PATTERN)
    else -> null
}
