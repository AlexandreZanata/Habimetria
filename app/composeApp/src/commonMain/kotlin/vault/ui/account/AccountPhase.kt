package vault.ui.account

import vault.account.AccountProfile

// Which screen the account shows. Rows of the table in
// docs/02-product/optional_account.md; being without network is said over IN.
sealed interface AccountPhase {
    // Not read from the phone yet.
    data object Opening : AccountPhase

    data object Out : AccountPhase

    // Null while the service has not told who it is in this process.
    data class In(val profile: AccountProfile?) : AccountPhase

    data object Ended : AccountPhase

    // A deletion was asked and nothing proves how it ended.
    data object DeletionUnknown : AccountPhase

    // The saved access cannot be read or belongs to another service: only
    // erasing it helps.
    data object Unreadable : AccountPhase
}

// What is being done now. One thing at a time.
enum class AccountWork { OPENING, ASKING_GOOGLE, ENTERING, LEAVING, ENDING_ACCESS, DELETING, CHECKING }
