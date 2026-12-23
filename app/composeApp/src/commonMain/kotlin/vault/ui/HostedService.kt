package vault.ui

// HTTPS origin of the optional hosted service. Null in local-only builds:
// the app then has no account entry point and sends nothing to Habimetria.
// Saving in the user's own Google Drive does not pass through it.
object HostedService {
    val ORIGIN: String? = null
}
