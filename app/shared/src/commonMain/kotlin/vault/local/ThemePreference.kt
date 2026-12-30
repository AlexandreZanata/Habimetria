package vault.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath

enum class ThemeMode(val code: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    companion object {
        val default = LIGHT
        fun parse(code: String?): ThemeMode = entries.firstOrNull { it.code == code } ?: default
    }
}

@Serializable
private data class ThemeFile(val mode: String = "")

// An interrupted erase may leave the old theme file behind. Start light
// until startup checks whether the database deletion committed.
class ThemeChoice internal constructor(private val store: ThemePreference, private var recovering: Boolean) {
    val mode = MutableStateFlow(if (recovering) ThemeMode.default else store.load())

    internal fun afterStartup() {
        if (!recovering) return
        mode.value = store.load()
        recovering = false
    }

    fun select(mode: ThemeMode) {
        store.save(mode)
        this.mode.value = mode
    }
}

// A small file instead of a table: the first frame needs the answer before
// the database is open. Only an explicit "system" follows the OS.
class ThemePreference(
    private val fs: FileSystem,
    private val filesDir: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun file() = "$filesDir/vault/theme.json".toPath()

    fun load(): ThemeMode {
        return try {
            if (!fs.exists(file())) return ThemeMode.default
            ThemeMode.parse(json.decodeFromString<ThemeFile>(fs.read(file()) { readUtf8() }).mode)
        } catch (_: Exception) {
            ThemeMode.default
        }
    }

    fun save(mode: ThemeMode) {
        fs.createDirectories("$filesDir/vault".toPath())
        val tmp = "$filesDir/vault/theme.json.tmp".toPath()
        fs.write(tmp) { writeUtf8(json.encodeToString(ThemeFile.serializer(), ThemeFile(mode.code))) }
        fs.atomicMove(tmp, file())
    }
}
