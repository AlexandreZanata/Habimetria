package vault.ui

// HTTPS origin of the optional hosted service. Null in local-only builds:
// the app then has no account entry point and asks for no network access.
object HostedService {
    val ORIGIN: String? = null
}
