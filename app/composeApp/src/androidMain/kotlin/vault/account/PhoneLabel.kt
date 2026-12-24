package vault.account

// How this phone is called in the list of phones: maker and model, as Android
// tells them. Several makers already repeat their name in the model.
internal fun phoneLabel(maker: String, model: String): String {
    val name = model.trim()
    val brand = maker.trim().replaceFirstChar { it.uppercase() }
    return if (name.startsWith(brand, ignoreCase = true)) name.replaceFirstChar { it.uppercase() } else "$brand $name".trim()
}
