package vault.account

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

/**
 * One question of the current session. Runs only inside [AccountSessions.guard]. A
 * refused access may only be old: the saved session is not lost for it. The renewal
 * decides, and then the question is asked once more.
 */
internal suspend fun <T> AccountSessions.authorized(ask: suspend (access: String) -> T): T {
    val access = accessLocked()
    try { return ask(access) } catch (e: SessionFailure) { if (!e.unauthorized) throw e }
    dropAccess()
    val renewed = accessLocked()
    return try { ask(renewed) } catch (e: SessionFailure) {
        // The server renews a session and refuses it: its failure, not the end of the session.
        throw if (e.unauthorized) checkNotNull(snapshot).unproven(SessionFailure("service_unavailable")) else e
    }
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
    LogoutResult(true, endedAtServer(saved, cached))
}

/** False only when this phone may still be in the server's list, which holds live sessions. */
private suspend fun AccountSessions.endedAtServer(saved: StoredSession, cached: String?): Boolean = try {
    val known = try { cached?.also { api.revoke(it, saved.sessionId) } } catch (e: SessionFailure) {
        // An old access ends nothing, but the secret still can.
        if (e.unauthorized) null else throw e
    }
    val secret = saved.refreshToken
    when {
        known != null -> true
        secret == null -> isOver(saved)
        else -> {
            val pair = api.refresh(secret, saved.deviceId)
            requireScope(pair, saved); pair.stored(api.origin, saved.deviceId)
            api.revoke(pair.access, saved.sessionId); true
        }
    }
} catch (e: SessionFailure) { e.unauthorized || isOver(saved) }
