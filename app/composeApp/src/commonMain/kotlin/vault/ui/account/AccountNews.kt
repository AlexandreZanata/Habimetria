package vault.ui.account

import vault.account.GoogleAnswer
import vault.ui.components.NoticeKind

// How the last thing asked ended, in words. `offersRetry`: reading the
// account again is what helps. `aboutDeletion`: how a deletion ended.
data class AccountNews(
    val text: String,
    val kind: NoticeKind,
    val offersRetry: Boolean = false,
    val aboutDeletion: Boolean = false,
)

internal val DELETED = AccountNews(DeletionStrings.done, NoticeKind.SUCCESS, aboutDeletion = true)
internal val NOT_DELETED = AccountNews(DeletionStrings.notDone, NoticeKind.WARNING, aboutDeletion = true)

// The saved access is there and will never open: only erasing it helps.
internal val UNREADABLE_CODES = setOf("storage_unavailable", "origin_mismatch")

// Nothing of the saved access can be used any more: entering again is what helps.
internal val ENDED_CODES = setOf("authentication_required", "sign_in_required", "account_not_deleted", "deletion_unprovable")

// Only who had asked to delete the account needs to know more than the page
// says: whether it still exists, or that nobody can tell any more.
internal fun endedNews(code: String, pages: AccountPages): AccountNews? = when (code) {
    "account_not_deleted" -> AccountNews(DeletionStrings.endedBefore, NoticeKind.WARNING, aboutDeletion = true)
    "deletion_unprovable" -> AccountNews(DeletionStrings.unprovable(pages.deletion), NoticeKind.WARNING, aboutDeletion = true)
    else -> null
}

// Google's own screen ended without an identity. Closing it is a choice, not
// an error; Google also answers this for a wrong setup, so something is said.
internal fun googleNews(answer: GoogleAnswer): AccountNews? = when (answer) {
    is GoogleAnswer.Identity -> null
    GoogleAnswer.Closed -> AccountNews(EntryStrings.closed, NoticeKind.INFO)
    GoogleAnswer.NoAccount -> AccountNews(EntryStrings.noGoogleAccount, NoticeKind.WARNING)
    GoogleAnswer.OutdatedServices -> AccountNews(EntryStrings.outdatedServices, NoticeKind.WARNING)
    GoogleAnswer.Interrupted -> AccountNews(EntryStrings.interrupted, NoticeKind.WARNING)
    GoogleAnswer.Unavailable -> AccountNews(EntryStrings.googleUnavailable, NoticeKind.WARNING)
}

// Google accepted and our service did not. Every try needs a new answer from
// Google, so the button is what tries again.
internal fun entryNews(code: String, pages: AccountPages): AccountNews = AccountNews(
    when (code) {
        "authentication_required", "sign_in_required" -> EntryStrings.refused
        "email_in_use" -> EntryStrings.emailInUse(pages.deletion)
        "session_limit" -> EntryStrings.tooManyPhones
        "network_unavailable" -> EntryStrings.noNetwork
        else -> commonText(code)
    },
    NoticeKind.WARNING,
)

// Something asked by who is in did not work.
internal fun sessionNews(code: String, pages: AccountPages): AccountNews = when (code) {
    "network_unavailable" -> AccountNews(AccountStrings.offline, NoticeKind.INFO, offersRetry = true)
    "hosted_data" -> AccountNews(DeletionStrings.hostedData(pages.deletion), NoticeKind.WARNING)
    "deletion_unknown" -> AccountNews(DeletionStrings.stillUnknown, NoticeKind.WARNING)
    "origin_mismatch" -> AccountNews(AccountStrings.otherService, NoticeKind.WARNING)
    "storage_unavailable" -> AccountNews(AccountStrings.unreadable, NoticeKind.WARNING)
    "not_found" -> AccountNews(AccountStrings.phoneGone, NoticeKind.INFO, offersRetry = true)
    else -> AccountNews(commonText(code), NoticeKind.WARNING, offersRetry = true)
}

private fun commonText(code: String): String = when (code) {
    "too_many_attempts" -> AccountStrings.tooManyTries
    "storage_locked" -> AccountStrings.phoneLocked
    "storage_unavailable" -> AccountStrings.unreadable
    "session_changed" -> AccountStrings.changedMeanwhile
    else -> AccountStrings.serviceDown
}
