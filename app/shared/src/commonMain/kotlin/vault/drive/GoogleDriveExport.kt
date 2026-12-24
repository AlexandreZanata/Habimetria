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

    override val settings: StateFlow<DriveSettings> get() = store.settings

    override fun copy(inspectionId: String, reportId: String): Flow<DriveCopy> = flow {
        emitAll(combine(store.state, runner.progress) { state, progress -> state.copyOf(inspectionId, reportId, progress) })
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun connect(): DriveConnection = when (val grant = access.connect()) {
        is DriveGrant.Granted -> withContext(Dispatchers.Default) { connected(grant.token) }
        DriveGrant.NeedsUser, DriveGrant.Refused -> DriveConnection.REFUSED
        DriveGrant.NotEnabled -> DriveConnection.NOT_ENABLED
        DriveGrant.Unreachable -> DriveConnection.UNREACHABLE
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
        val before = store.state.value
        telling.withLock {
            store.leave()
            schedule.cancel()
        }
        !before.connected || access.revoke(before.account)
    }

    override suspend fun forget(inspectionId: String) = unqueue { it.forgotten(inspectionId) }

    override suspend fun hasCopy(inspectionId: String): Boolean =
        withContext(Dispatchers.Default) { store.state.value.holdsFilesOf(inspectionId) }

    override suspend fun run(): DriveRun = withContext(Dispatchers.Default) { runner.run() }

    // One try is enough here: the user is looking at the screen, and the
    // e-mail can also be learned by the first run.
    private suspend fun connected(token: String): DriveConnection {
        val account = try {
            DriveCalls(access, pause, waits = 0, token = token).make { api.account(it) }
        } catch (e: DriveException) {
            when (e.fault.problem()) {
                DriveProblem.RECONNECT -> return DriveConnection.REFUSED
                DriveProblem.REFUSED_BY_GOOGLE -> return DriveConnection.NOT_ENABLED
                else -> null
            }
        }
        queue { state ->
            val other = account != null && state.account != null && !account.equals(state.account, ignoreCase = true)
            if (other) state.movedTo(account)
            else state.copy(connected = true, account = account ?: state.account, lostPermission = false)
                .triedAgain(::newTicket) { it.pending?.problem == DriveProblem.RECONNECT }
        }
        return DriveConnection.CONNECTED
    }

    // A new request makes the system start the file on its way over, so a
    // second tap that changes nothing asks only when nothing is being sent.
    private suspend fun queue(change: (DriveState) -> DriveState) = withContext(Dispatchers.Default) {
        telling.withLock {
            val before = store.state.value
            val after = store.update(change)
            if (after.anyWaiting && (after != before || runner.progress.value == null)) schedule.request(after.wifiOnly)
        }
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
        problem != null -> DriveCopy.Stopped(pending.contents, problem)
        progress?.ticket == pending.ticket -> DriveCopy.Sending(pending.contents, progress.sent, progress.total)
        else -> DriveCopy.Waiting(pending.contents, wifiOnly)
    }
}
