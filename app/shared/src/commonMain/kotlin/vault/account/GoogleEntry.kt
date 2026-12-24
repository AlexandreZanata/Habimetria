package vault.account

/** Google's own screen, which only the platform can open. */
interface GoogleEntry {
    /** Asks for the basic identity once. Never throws for what the person did. */
    suspend fun ask(): GoogleAnswer

    /** Makes Google forget the choice on this phone; removes no permission. */
    suspend fun forget()
}

sealed interface GoogleAnswer {
    /** Proof for one entry: lives in memory until it is sent, once. */
    class Identity(val idToken: String, val nonce: String) : GoogleAnswer {
        override fun toString() = "[google identity redacted]"
    }

    /** The screen was closed. Google also answers this for a wrong setup. */
    data object Closed : GoogleAnswer

    /** There is no Google Account on the phone. */
    data object NoAccount : GoogleAnswer

    /** Google services are old, off or missing. */
    data object OutdatedServices : GoogleAnswer

    /** Something stopped it halfway; trying again may work. */
    data object Interrupted : GoogleAnswer

    data object Unavailable : GoogleAnswer
}
