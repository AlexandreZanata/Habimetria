package vault.ui.account

// Public pages of the same service, which open in the browser. They answer
// also for who has no session, or no app any more.
class AccountPages(origin: String) {
    val terms = "$origin/termos/"
    val policy = "$origin/privacidade/"
    val deletion = "$origin/excluir-conta/"
}
