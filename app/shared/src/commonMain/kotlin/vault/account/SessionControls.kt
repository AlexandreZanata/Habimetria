package vault.account

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock

suspend fun AccountSessions.profile(): AccountProfile = guard.withLock {
    authorized { access ->
        api.profile(access).also { if (it.id != snapshot?.userId) throw SessionFailure("invalid_response") }
    }
}

suspend fun AccountSessions.devices(): List<DeviceSession> = guard.withLock { authorized { api.devices(it) } }

suspend fun AccountSessions.revokeDevice(id: String) = guard.withLock {
    authorized { api.revoke(it, id) }
    snapshot?.takeIf { it.sessionId == id }?.let { vault.compareAndSet(it, null); clearMemory() }
}

/** One question of the current session. Runs only inside [AccountSessions.guard]. */
internal suspend fun <T> AccountSessions.authorized(ask: suspend (access: String) -> T): T {
    val access = accessLocked()
    val current = checkNotNull(snapshot)
    val answer = try { ask(access) } catch (e: SessionFailure) {
        throw if (e.code == "authentication_required") ended(current) else current.unproven(e)
    }
    if (current.deletionAsked) unmark(current)
    return answer
}

suspend fun AccountSessions.logout(): LogoutResult = guard.withLock {
    val saved = vault.read()
    if (saved == null) { clearMemory(); return@withLock LogoutResult(true, false) }
    requireOrigin(saved)
    if (snapshot != null && (snapshot?.userId != saved.userId || snapshot?.sessionId != saved.sessionId)) {
        clearMemory(); throw SessionFailure("session_changed")
    }
    val cached = cachedAccess(saved)
    if (!vault.compareAndSet(saved, null)) throw SessionFailure("session_changed")
    clearMemory()
    val revoked = try {
        val access = cached ?: saved.refreshToken?.let { secret ->
            api.refresh(secret, saved.deviceId).also { requireScope(it, saved); it.stored(api.origin, saved.deviceId) }.access
        }
        if (access == null) false else { api.revoke(access, saved.sessionId); true }
    } catch (e: CancellationException) { throw e
    } catch (_: SessionFailure) { false }
    LogoutResult(true, revoked)
}
