package vault.account

import kotlinx.coroutines.sync.withLock

/**
 * Erases the account at the server and then forgets it here. The saved record is
 * marked before asking: if the answer is lost, the next access finds out whether
 * the account still exists instead of asking the person to enter again.
 */
suspend fun AccountSessions.deleteAccount() = guard.withLock {
    // The session is proved alive first. After this, one that no longer exists
    // was ended by the deletion and not, for example, from another phone.
    val access = authorized { api.profile(it); it }
    val current = checkNotNull(snapshot)
    val marked = current.copy(deletionAsked = true)
    if (!vault.compareAndSet(current, marked)) throw SessionFailure("session_changed")
    snapshot = marked
    try { api.deleteAccount(access) } catch (e: SessionFailure) {
        if (e.code == "authentication_required") throw ended(marked)
        // Lost on the way, or a failure that may come after the deletion.
        if (!e.refused) throw marked.unproven(e)
        unmark(marked)
        throw e
    }
    clearMemory()
    // The account is gone even if the phone cannot erase the record now: the mark
    // stays with it, and the next access says the same.
    try { vault.compareAndSet(marked, null) } catch (_: SessionFailure) { }
}

/** While a deletion waits for proof, no other failure says what happened. */
internal fun StoredSession.unproven(e: SessionFailure) =
    if (deletionAsked) SessionFailure("deletion_unknown") else e

/** The server said that this session is over; with the mark, so is the account. */
internal suspend fun AccountSessions.ended(current: StoredSession): SessionFailure {
    vault.compareAndSet(current, null); clearMemory()
    return SessionFailure(if (current.deletionAsked) "account_deleted" else "authentication_required")
}

/** The server still knows the session, so the account was not deleted. */
internal suspend fun AccountSessions.unmark(marked: StoredSession) {
    val alive = marked.copy(deletionAsked = false)
    if (!vault.compareAndSet(marked, alive)) throw SessionFailure("session_changed")
    snapshot = alive
}
