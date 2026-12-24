package vault.account

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant

/** Only moves forward, and counts the time the phone sleeps: the server does too. */
fun interface SessionClock { fun millis(): Long }

/**
 * Connected authority only; never reads/writes a local collection or queue.
 * One instance serves the whole process: every operation that touches the vault
 * or the access in memory holds [guard], which is not reentrant. Functions named
 * `...Locked` and the internal extensions run inside it and never take it again.
 */
class AccountSessions(
    internal val api: AccountApi,
    internal val vault: SessionVault,
    private val deviceId: suspend () -> String,
    private val platform: String,
    label: String,
    private val clock: SessionClock,
    private val now: () -> Instant = Clock.System::now,
) {
    internal val guard = Mutex()
    private val label = deviceLabel(label, platform)
    private val user = MutableStateFlow<String?>(null)
    val currentUser: StateFlow<String?> = user
    private val session = MutableStateFlow<String?>(null)

    /** The [DeviceSession.id] of this phone in the list of phones. */
    val currentSession: StateFlow<String?> = session
    internal var snapshot: StoredSession? = null
    private var access: String? = null
    private var deadline = 0L
    /** The answer to a renewal that the phone, locked meanwhile, did not let be saved yet. */
    private var answered: Answered? = null
    private class Answered(val pending: StoredSession, val save: suspend () -> String)
    /** A renewal proved that a deletion asked before did not happen, and nobody was told yet. */
    internal var deletionDenied = false

    /** Opens a session with a fresh proof. A lost answer needs another proof. */
    suspend fun enter(identity: GoogleAnswer.Identity) = guard.withLock {
        val origin = api.origin
        val previous = vault.read()
        if (previous != null) {
            requireOrigin(previous)
            if (usableSecret(previous) != null) throw SessionFailure("already_connected")
        }
        val device = deviceId()
        if (!ID.matches(device)) throw SessionFailure("invalid_request")
        val pair = api.enter(identity, device, platform, label)
        val record = pair.stored(origin, device)
        // A session that already ended stays saved until another replaces it.
        if (!vault.compareAndSet(previous, record)) throw SessionFailure("session_changed")
        remember(pair, record)
    }

    suspend fun accessToken(): String = guard.withLock { accessLocked() }

    fun validateOrigin() { api.origin }
    suspend fun hasSavedSession(): Boolean = guard.withLock {
        val saved = vault.read() ?: return@withLock false
        requireOrigin(saved)
        true
    }

    internal suspend fun accessLocked(): String {
        val saved = vault.read() ?: run { clearMemory(); throw SessionFailure("authentication_required") }
        requireOrigin(saved)
        if (snapshot != null && (snapshot?.userId != saved.userId || snapshot?.sessionId != saved.sessionId)) {
            clearMemory(); throw SessionFailure("session_changed")
        }
        answered?.let { if (it.pending == saved) return settle(it) }
        // After asking for a deletion only a renewal tells whether the account exists.
        access?.takeIf { !saved.deletionAsked && clock.millis() < deadline }?.let {
            if (snapshot == saved) return it
            clearMemory(); throw SessionFailure("session_changed")
        }
        val secret = usableSecret(saved)
        if (secret == null) { clearMemory(); throw saved.unproven(SessionFailure("sign_in_required")) }
        // The secret works once, so it is spent only when the service answers.
        try { api.ping() } catch (e: SessionFailure) { throw saved.unproven(e) }
        return rotate(saved, secret)
    }

    private suspend fun rotate(saved: StoredSession, secret: String): String {
        val pending = saved.copy(refreshToken = null)
        if (!vault.compareAndSet(saved, pending)) { clearMemory(); throw SessionFailure("session_changed") }
        // Whoever is in stays in while the answer is on its way.
        dropAccess()
        try {
            val pair = api.refresh(secret, saved.deviceId)
            requireScope(pair, saved)
            val next = pair.stored(api.origin, saved.deviceId)
            return settle(Answered(pending) {
                if (!vault.compareAndSet(pending, next)) throw SessionFailure("session_changed")
                remember(pair, next)
                if (saved.deletionAsked) deletionDenied = true
                pair.access
            })
        } catch (e: CancellationException) { throw e
        } catch (e: SessionFailure) {
            throw when {
                e.code == "storage_locked" -> e
                // Refused by the limit, before the secret was looked at.
                e.code == "too_many_attempts" -> { vault.compareAndSet(pending, saved); saved.unproven(e) }
                e.unauthorized -> return settle(Answered(pending) { throw ended(pending, e) })
                // Without an answer the mark stays, or the person would be asked to enter again.
                saved.deletionAsked && e.code != "session_changed" -> { clearMemory(); pending.unproven(e) }
                else -> {
                    clearMemory()
                    vault.compareAndSet(pending, null)
                    if (e.code == "session_changed") e else SessionFailure("sign_in_required")
                }
            }
        }
    }

    /** The secret is spent, so an answer that cannot be saved now waits for the next question. */
    private suspend fun settle(answer: Answered): String {
        answered = answer
        try { return answer.save().also { answered = null } } catch (e: SessionFailure) {
            if (e.code != "storage_locked") answered = null
            throw e
        }
    }

    /**
     * Null when an earlier refresh was lost or the session is over. The clock of the
     * phone may be wrong: it only avoids a useless request, and the record stays.
     * After asking for a deletion the request is not useless: the answer says something.
     */
    private fun usableSecret(saved: StoredSession) = saved.refreshToken?.takeIf { saved.deletionAsked || !isOver(saved) }

    /** Past the end the server gave, by the clock of the server when an answer brought it. */
    internal fun isOver(saved: StoredSession, at: Instant? = null): Boolean {
        val end = Instant.parseOrNull(saved.refreshExpiresAt)
        return end != null && (at ?: now()) >= end
    }

    internal fun requireOrigin(record: StoredSession) {
        if (record.origin != api.origin) throw SessionFailure("origin_mismatch")
    }
    internal fun requireScope(pair: SessionPair, saved: StoredSession) {
        if (pair.id != saved.sessionId || pair.user != saved.userId) throw SessionFailure("invalid_response")
    }
    internal fun remember(pair: SessionPair, record: StoredSession) {
        snapshot = record; access = pair.access
        val duration = pair.seconds * 1000L
        deadline = clock.millis() + duration - minOf(5000L, duration / 10)
        user.value = record.userId; session.value = record.sessionId
    }
    internal fun dropAccess() { access = null; deadline = 0 }
    internal fun clearMemory() {
        dropAccess(); snapshot = null; answered = null; deletionDenied = false; user.value = null; session.value = null
    }
    internal fun cachedAccess(saved: StoredSession) = access?.takeIf { snapshot == saved && clock.millis() < deadline }

    /** Explicit recovery for corrupt/locked-out stored connection state. */
    suspend fun forget() = guard.withLock { vault.erase(); clearMemory() }
    /** Only when nobody in the process will use it any more. */
    fun close() { clearMemory(); api.close() }
}
