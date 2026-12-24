package vault.account

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.TimeSource

fun interface SessionClock { fun millis(): Long }
class MonotonicSessionClock : SessionClock {
    private val start = TimeSource.Monotonic.markNow()
    override fun millis() = start.elapsedNow().inWholeMilliseconds
}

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
    private val clock: SessionClock = MonotonicSessionClock(),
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
        access?.takeIf { clock.millis() < deadline }?.let {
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
        clearMemory()
        try {
            val pair = api.refresh(secret, saved.deviceId)
            requireScope(pair, saved)
            val next = pair.stored(api.origin, saved.deviceId)
            if (!vault.compareAndSet(pending, next)) throw SessionFailure("session_changed")
            remember(pair, next)
            return pair.access
        } catch (e: CancellationException) { throw e
        } catch (e: SessionFailure) {
            throw when {
                // Refused by the limit, before the secret was looked at.
                e.code == "too_many_attempts" -> { vault.compareAndSet(pending, saved); saved.unproven(e) }
                saved.deletionAsked && e.code == "authentication_required" -> ended(pending)
                // Without an answer the mark stays, or the person would be asked to enter again.
                saved.deletionAsked && e.code != "session_changed" -> pending.unproven(e)
                else -> {
                    vault.compareAndSet(pending, null)
                    if (e.code == "session_changed") e else SessionFailure("sign_in_required")
                }
            }
        }
    }

    /**
     * Null when an earlier refresh was lost or the session is over. The clock of the
     * phone may be wrong: it only avoids a useless request, and the record stays.
     */
    private fun usableSecret(saved: StoredSession): String? {
        val end = Instant.parseOrNull(saved.refreshExpiresAt)
        return saved.refreshToken?.takeUnless { end != null && now() >= end }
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
    internal fun clearMemory() { snapshot = null; access = null; deadline = 0; user.value = null; session.value = null }
    internal fun cachedAccess(saved: StoredSession) = access?.takeIf { snapshot == saved && clock.millis() < deadline }

    /** Explicit recovery for corrupt/locked-out stored connection state. */
    suspend fun forget() = guard.withLock { vault.erase(); clearMemory() }
    /** Only when nobody in the process will use it any more. */
    fun close() { clearMemory(); api.close() }
}
