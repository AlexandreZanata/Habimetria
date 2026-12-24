package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.*

class ThemePreferenceTest {
    private val fs = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("theme")).toString()
    private val file = "$directory/vault/theme.json".toPath()

    @AfterTest fun cleanUp() = fs.deleteRecursively(directory.toPath(), mustExist = false)

    @Test fun choiceSurvivesARestartAndStartsWithTheSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemePreference(fs, directory).load())
        ThemeMode.entries.forEach { mode ->
            ThemePreference(fs, directory).save(mode)
            assertEquals(mode, ThemePreference(fs, directory).load())
            assertEquals("{\"mode\":\"${mode.name.lowercase()}\"}", fs.read(file) { readUtf8() })
        }
    }

    @Test fun unknownCodeAndDamagedFileFollowTheSystem() {
        fs.createDirectories(file.parent!!)
        listOf("{\"mode\":\"sepia\"}", "{\"mode\":", "{}", "").forEach { content ->
            fs.write(file) { writeUtf8(content) }
            assertEquals(ThemeMode.SYSTEM, ThemePreference(fs, directory).load(), content)
        }
    }
}
