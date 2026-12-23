package vault.drive

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath
import vault.local.localWrite

// Keeps `vault/drive/state.json`, read on first use and replaced whole.
// Without a readable file the app is not connected; the files that are in
// the Drive are not affected.
internal class DriveStateStore(private val fs: FileSystem, filesDir: String) {
    private val file = "$filesDir/vault/drive/state.json".toPath()
    private val json = Json { ignoreUnknownKeys = true }
    private val held by lazy { MutableStateFlow(load()) }
    private val shown by lazy { MutableStateFlow(held.value.settings()) }

    val state: StateFlow<DriveState> get() = held
    val settings: StateFlow<DriveSettings> get() = shown

    // Throws when the phone cannot write; nothing changes then. The full
    // erase holds the same lock and takes the file away: what a run still
    // remembers from before must not be written back.
    suspend fun update(change: (DriveState) -> DriveState): DriveState = localWrite {
        val before = if (held.value != DriveState() && !fs.exists(file)) DriveState() else held.value
        val after = change(before)
        if (after != held.value) {
            write(after)
            show(after)
        }
        after
    }

    // Leaving works on a full disk too: deleting needs no space.
    suspend fun leave() = localWrite {
        val options = DriveState(wifiOnly = held.value.wifiOnly, lastContents = held.value.lastContents)
        show(options)
        try { write(options) } catch (_: IOException) { write(DriveState()) }
    }

    private fun show(state: DriveState) {
        held.value = state
        shown.value = state.settings()
    }

    private fun write(state: DriveState) {
        val folder = file.parent!!
        if (state == DriveState()) return fs.deleteRecursively(folder)
        fs.createDirectories(folder)
        val staged = folder / "state.json.tmp"
        fs.write(staged) { writeUtf8(json.encodeToString(DriveState.serializer(), state)) }
        fs.atomicMove(staged, file)
    }

    private fun load(): DriveState = try {
        if (fs.exists(file)) json.decodeFromString(DriveState.serializer(), fs.read(file) { readUtf8() }) else DriveState()
    } catch (_: Exception) {
        DriveState()
    }
}

private fun DriveState.settings() = DriveSettings(connected, account, lostPermission, wifiOnly, lastContents, folders[ROOT_KEY]?.link)
