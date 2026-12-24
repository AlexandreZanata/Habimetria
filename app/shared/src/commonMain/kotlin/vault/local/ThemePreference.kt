package vault.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath

enum class ThemeMode(val code: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    companion object {
        fun parse(code: String?): ThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

@Serializable
private data class ThemeFile(val mode: String = "")

// A small file instead of a table: the first frame needs the answer before
// the database is open. Anything unreadable follows the system.
class ThemePreference(
    private val fs: FileSystem,
    private val filesDir: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private fun file() = "$filesDir/vault/theme.json".toPath()

    fun load(): ThemeMode {
        if (!fs.exists(file())) return ThemeMode.SYSTEM
        return try {
            ThemeMode.parse(json.decodeFromString<ThemeFile>(fs.read(file()) { readUtf8() }).mode)
        } catch (_: Exception) {
            ThemeMode.SYSTEM
        }
    }

    fun save(mode: ThemeMode) {
        fs.createDirectories("$filesDir/vault".toPath())
        val tmp = "$filesDir/vault/theme.json.tmp".toPath()
        fs.write(tmp) { writeUtf8(json.encodeToString(ThemeFile.serializer(), ThemeFile(mode.code))) }
        fs.atomicMove(tmp, file())
    }
}
