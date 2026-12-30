package vault.drive

import kotlinx.coroutines.CancellationException
import vault.local.deviceNowIso

// How often a sending starts over from the folders when the user changes
// them in the Drive at the same time.
private const val ROUNDS = 3

// Sends one Report: folders before files, the PDF before the photos. Each
// step is stored before the next, so it may stop anywhere, and the next run
// goes on with the same IDs.
internal class DriveDelivery(
    private val report: DriveReport,
    private val plan: DrivePlan,
    private val store: DriveStateStore,
    private val sources: DriveSources,
    private val api: DriveApi,
    newCalls: (accept: suspend (token: String) -> Unit) -> DriveCalls,
    private val onProgress: (sent: Int, total: Int) -> Unit,
) {
    private val ticket = requireNotNull(report.pending).ticket
    private val calls = newCalls(::checkAccount)
    private val folderIds = mutableMapOf<String, String>()
    private val spareIds = mutableListOf<String>()

    suspend fun send() {
        showProgress()
        repeat(ROUNDS) {
            try {
                return sendAll()
            } catch (e: DriveException) {
                if (e.fault != DriveFault.NOT_FOUND) throw e
            }
        }
        throw DriveException(DriveFault.REFUSED)
    }

    // The phone may hold permissions of several accounts, and a token that
    // ends halfway may be followed by one of another account.
    private suspend fun checkAccount(token: String) {
        val user = api.account(token)
        record { state ->
            if (!state.belongsTo(user)) throw DriveException(DriveFault.OTHER_ACCOUNT)
            state.copy(account = user.email ?: state.account, permissionId = user.permissionId)
        }
    }

    private suspend fun sendAll() {
        folderIds.clear()
        for (file in plan.files) {
            // Also for a file already there: its folder may be gone.
            val parentId = folderId(file.folder)
            val known = store.state.value.file(file.folder, file.key)
            when {
                known?.confirmed == ticket -> Unit
                known?.confirmed != null && isStillThere(file, known.id) -> confirm(file, known.id)
                else -> sendFile(file, parentId)
            }
            showProgress()
        }
    }

    // An earlier tap saved it, and since then the user may have deleted or
    // replaced it in the Drive.
    private suspend fun isStillThere(file: PlannedFile, id: String): Boolean {
        val there = readOrNull(id)
        if (there != null && !there.trashed && !there.isInformed) throw DriveException(DriveFault.PASSING)
        val same = there != null && !there.trashed && there.matches(id, sources.checked(report, file))
        if (!same) giveUp(file)
        return same
    }

    private suspend fun folderId(key: String): String = folderIds.getOrPut(key) {
        val planned = plan.folders.getValue(key)
        val parentId = planned.parent?.let { folderId(it) }
        val known = store.state.value.folders[key]
        if (known?.created == true) {
            val there = readOrNull(known.id)
            if (there != null && !there.trashed) return@getOrPut known.id
            record { it.withoutFolder(key) }
        }
        createFolder(key, planned.name, parentId)
    }

    private suspend fun createFolder(key: String, name: String, parentId: String?): String {
        val id = store.state.value.folders[key]?.id ?: newId { id -> record { it.withFolder(key, DriveFolder(id)) } }
        val made = create(id, { record { it.withoutFolder(key) } }) { api.createFolder(it, id, name, parentId) }
        record { it.withFolder(key, DriveFolder(id, created = true, link = made.webViewLink)) }
        return id
    }

    private suspend fun sendFile(file: PlannedFile, parentId: String) {
        val upload = sources.checked(report, file)
        val id = store.state.value.file(file.folder, file.key)?.id
            ?: newId { id -> record { it.withFile(file.folder, file.key, DriveFile(id)) } }
        var there = create(id, { giveUp(file) }) { api.upload(it, id, file.name, parentId, upload) }
        if (!there.isInformed) there = calls.make { api.read(it, id) }
        // Not confirmed yet is not the same as wrong.
        if (!there.isInformed) throw DriveException(DriveFault.PASSING)
        if (!there.matches(id, upload)) {
            giveUp(file)
            throw DriveException(DriveFault.REFUSED)
        }
        confirm(file, id)
    }

    private suspend fun confirm(file: PlannedFile, id: String) = record {
        val sent = it.withFile(file.folder, file.key, DriveFile(id, confirmed = ticket))
        if (file.photoId == null) sent.withSavedPdf(ticket, deviceNowIso()) else sent
    }

    private suspend fun giveUp(file: PlannedFile) = record { it.withoutFile(file.folder, file.key) }

    // The answer to an earlier attempt may have been lost. Google then says
    // that the ID is taken, and what is there tells how that attempt ended.
    private suspend fun create(id: String, giveUpId: suspend () -> Unit, request: suspend (String) -> DriveItem): DriveItem {
        val there = try {
            calls.make(request)
        } catch (e: DriveException) {
            // An ID that Google does not take now would never be taken.
            if (e.fault == DriveFault.REFUSED) giveUpId()
            if (e.fault != DriveFault.ID_IN_USE) throw e
            readOrNull(id)
        }
        if (there != null && !there.trashed) return there
        giveUpId()
        throw DriveException(DriveFault.NOT_FOUND)
    }

    private suspend fun readOrNull(id: String): DriveItem? = try {
        calls.make { api.read(it, id) }
    } catch (e: DriveException) {
        if (e.fault == DriveFault.NOT_FOUND) null else throw e
    }

    // Google learns about an ID only after `remember` stored it.
    private suspend fun newId(remember: suspend (String) -> Unit): String {
        if (spareIds.isEmpty()) spareIds += calls.make { api.newIds(it) }
        return spareIds.removeAt(spareIds.lastIndex).also { remember(it) }
    }

    // Once the user cancelled, nothing of this sending is written any more
    // and no further request leaves.
    private suspend fun record(change: (DriveState) -> DriveState) {
        val after = store.update { if (it.isWaiting(ticket)) change(it) else it }
        if (!after.isWaiting(ticket)) throw CancellationException("no longer wanted")
    }

    private fun showProgress() {
        val state = store.state.value
        onProgress(plan.files.count { state.file(it.folder, it.key)?.confirmed == ticket }, plan.files.size)
    }
}
