package vault.drive

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import vault.local.LocalSession
import vault.local.newLocalId

// Saves Reports in the user's Google Drive. Create one per process: two
// would write the same state file. Nothing is read, opened or asked of
// Google before the first use.
class GoogleDriveExport internal constructor(
    session: LocalSession,
    private val access: DriveAccess,
    private val schedule: DriveSchedule,
    http: DriveHttp,
    fs: FileSystem,
    private val pause: suspend (Long) -> Unit,
) : DriveExport {
    constructor(
        session: LocalSession,
        access: DriveAccess,
        schedule: DriveSchedule,
        engine: HttpClientEngineFactory<*>,
        fs: FileSystem = FileSystem.SYSTEM,
    ) : this(session, access, schedule, DriveHttp { HttpClient(engine) { driveTransport() } }, fs, { delay(it) })

    private val store = DriveStateStore(fs, session.filesDir)
    private val api = DriveApi(http)
    private val runner = DriveRunner(store, DriveSources(session, fs), api) { accept ->
        DriveCalls(access, pause, account = { store.state.value.account }, accept = accept)
    }

    // Held while the queue changes and the system hears about it, so that a
    // cancel never takes away what a tap right after it asked for.
    private val telling = Mutex()
    private var connectionRequest = 0L

    override val settings: StateFlow<DriveSettings> get() = store.settings

    override fun copy(inspectionId: String, reportId: String): Flow<DriveCopy> = flow {
        emitAll(combine(store.state, runner.progress) { state, progress -> state.copyOf(inspectionId, reportId, progress) })
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun connect(): DriveConnection {
        val request = telling.withLock { ++connectionRequest }
        return when (val grant = access.connect()) {
            is DriveGrant.Granted -> withContext(Dispatchers.Default) { connected(grant, request) }
            DriveGrant.NeedsUser, DriveGrant.Refused -> DriveConnection.REFUSED
            DriveGrant.NotEnabled -> DriveConnection.NOT_ENABLED
            DriveGrant.Unreachable -> DriveConnection.UNREACHABLE
        }
    }

    override suspend fun save(inspectionId: String, reportId: String, contents: DriveContents) = queue { state ->
        val pending = state.report(inspectionId, reportId)?.pending
        when {
            // The same tap twice.
            pending?.problem == null && pending?.contents == contents -> state
            else -> state.asked(inspectionId, reportId, DrivePending(newTicket(), contents, state.missingPermission()))
        }
    }

    override suspend fun cancel(inspectionId: String, reportId: String) = unqueue { it.withdrawn(inspectionId, reportId) }

    override suspend fun retry(inspectionId: String, reportId: String) = queue { state ->
        if (!state.connected) state
        else state.triedAgain(::newTicket) { it.inspectionId == inspectionId && it.reportId == reportId }
    }

    override suspend fun setWifiOnly(value: Boolean) = queue { it.copy(wifiOnly = value) }

    // The system may have lost the request. With nothing waiting, nothing
    // is asked of it.
    suspend fun requestWaiting() = queue { it }

    override suspend fun disconnect(): Boolean = withContext(Dispatchers.Default) {
        val before = telling.withLock {
            ++connectionRequest
            val current = store.state.value
            store.leave()
            schedule.cancel()
            current
        }
        !before.connected || access.revoke(before.account, before.permissionId)
    }

    override suspend fun forget(inspectionId: String) = unqueue { it.forgotten(inspectionId) }

    override suspend fun hasCopy(inspectionId: String): Boolean =
        withContext(Dispatchers.Default) { store.state.value.holdsFilesOf(inspectionId) }

    override suspend fun run(): DriveRun = withContext(Dispatchers.Default) { runner.run() }

    // Check the exact token selected on Google's screen. A silent fallback
    // here could identify a different account on a multi-account phone.
    private suspend fun connected(grant: DriveGrant.Granted, request: Long): DriveConnection {
        val user = try {
            api.account(grant.token)
        } catch (e: DriveException) {
            if (e.fault == DriveFault.UNAUTHORIZED) access.discard(grant.token)
            return when (e.fault.problem()) {
                DriveProblem.RECONNECT -> DriveConnection.REFUSED
                DriveProblem.REFUSED_BY_GOOGLE -> DriveConnection.NOT_ENABLED
                else -> DriveConnection.UNREACHABLE
            }
        }
        return telling.withLock {
            if (request != connectionRequest) return@withLock DriveConnection.REFUSED
            val before = store.state.value
            grant.activate(user.permissionId) {
                store.update { state ->
                    if (state.connected && !state.belongsTo(user)) state.movedTo(user)
                    else state.copy(
                        connected = true, account = user.email ?: state.account,
                        permissionId = user.permissionId, lostPermission = false,
                    ).triedAgain(::newTicket) { it.pending?.problem == DriveProblem.RECONNECT && !it.pending.needsConfirmation }
                }
            }
            scheduleWaiting(before, store.state.value)
            DriveConnection.CONNECTED
        }
    }

    // A new request makes the system start the file on its way over, so a
    // second tap that changes nothing asks only when nothing is being sent.
    private suspend fun queue(change: (DriveState) -> DriveState) = withContext(Dispatchers.Default) {
        telling.withLock {
            val before = store.state.value
            scheduleWaiting(before, store.update(change))
        }
    }

    private fun scheduleWaiting(before: DriveState, after: DriveState) {
        if (after.anyWaiting && (after != before || runner.progress.value == null)) schedule.request(after.wifiOnly)
    }

    private suspend fun unqueue(change: (DriveState) -> DriveState) = withContext(Dispatchers.Default) {
        telling.withLock {
            val waited = store.state.value.anyWaiting
            val after = store.update(change)
            if (waited && !after.anyWaiting) schedule.cancel()
        }
    }

    private fun newTicket() = newLocalId("drv")
}

private fun DriveState.missingPermission(): DriveProblem? = if (connected) null else DriveProblem.RECONNECT

private fun DriveState.copyOf(inspectionId: String, reportId: String, progress: DriveProgress?): DriveCopy {
    val report = report(inspectionId, reportId) ?: return DriveCopy.None
    val pending = report.pending
    val problem = pending?.problem
    return when {
        pending == null -> report.saved?.let { DriveCopy.Saved(it.contents, it.at, folders[inspectionKey(inspectionId)]?.link) } ?: DriveCopy.None
        problem != null -> DriveCopy.Stopped(pending.contents, problem, pending.needsConfirmation && connected && !lostPermission)
        progress?.ticket == pending.ticket -> DriveCopy.Sending(pending.contents, progress.sent, progress.total)
        else -> DriveCopy.Waiting(pending.contents, wifiOnly)
    }
}
