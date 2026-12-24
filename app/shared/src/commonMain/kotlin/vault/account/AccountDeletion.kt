package vault.account

import kotlinx.coroutines.sync.withLock

/**
 * Erases the account at the server and then forgets it here. The saved record is
 * marked before asking: if the answer is lost, the next renewal finds out whether
 * the account still exists instead of asking the person to enter again.
 */
suspend fun AccountSessions.deleteAccount() = guard.withLock {
    // The session is proved alive first, so without network nothing is marked.
    authorized { api.profile(it) }
    authorized { askDeletion(it) }
    val marked = snapshot
    clearMemory()
    // The account is gone even if the phone cannot erase the record now: the mark
    // stays with it, and the next access says the same.
    try { vault.compareAndSet(marked, null) } catch (_: SessionFailure) { }
}

/** True once after a renewal proved that a deletion asked before did not happen. */
suspend fun AccountSessions.takeDeletionDenial(): Boolean = guard.withLock { deletionDenied.also { deletionDenied = false } }

private suspend fun AccountSessions.askDeletion(access: String) {
    val current = checkNotNull(snapshot)
    val marked = current.copy(deletionAsked = true)
    if (!vault.compareAndSet(current, marked)) throw SessionFailure("session_changed")
    snapshot = marked; deletionDenied = false
    try { api.deleteAccount(access) } catch (e: SessionFailure) {
        when {
            // The server looked at the account: only the session ended meanwhile.
            e.code == "session_ended" -> throw ended(marked, e)
            // Also the answer to a request repeated after the deletion: the renewal knows.
            e.unauthorized -> throw e
            // Lost on the way, or a failure that may come after the deletion.
            !e.refused -> throw marked.unproven(e)
        }
        val alive = marked.copy(deletionAsked = false)
        if (!vault.compareAndSet(marked, alive)) throw SessionFailure("session_changed")
        snapshot = alive
        throw e
    }
}

/** While a deletion waits for proof, no other failure says what happened. */
internal fun StoredSession.unproven(e: SessionFailure) =
    if (deletionAsked) SessionFailure("deletion_unknown") else e

/**
 * The server refused the saved session, so it is forgotten here. What that says about
 * the account: docs/03-architecture/account_deletion.md, "In the app".
 */
internal suspend fun AccountSessions.ended(current: StoredSession, e: SessionFailure): SessionFailure {
    vault.compareAndSet(current, null); clearMemory()
    return SessionFailure(when {
        !current.deletionAsked -> "sign_in_required"
        e.code == "session_ended" -> "account_not_deleted"
        e.code == "authentication_required" && !isOver(current, e.at) -> "account_deleted"
        else -> "deletion_unprovable"
    })
}
