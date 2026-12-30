package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.test.*

class ThemePreferenceTest {
    private val fs = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve(newLocalId("theme")).toString()
    private val file = "$directory/vault/theme.json".toPath()

    @AfterTest fun cleanUp() = fs.deleteRecursively(directory.toPath(), mustExist = false)

    @Test fun startsLightAndKeepsExplicitChoicesAcrossRestarts() {
        assertEquals(ThemeMode.LIGHT, ThemePreference(fs, directory).load())
        assertFalse(fs.exists(file))
        ThemeMode.entries.forEach { mode ->
            ThemePreference(fs, directory).save(mode)
            assertEquals(mode, ThemePreference(fs, directory).load())
            assertEquals("{\"mode\":\"${mode.name.lowercase()}\"}", fs.read(file) { readUtf8() })
        }
    }

    @Test fun removingThePreferenceRestoresLightMode() {
        val preference = ThemePreference(fs, directory)
        preference.save(ThemeMode.DARK)
        fs.delete(file)
        assertEquals(ThemeMode.LIGHT, preference.load())
    }

    @Test fun unknownCodeAndDamagedFileStartLight() {
        fs.createDirectories(file.parent!!)
        listOf("{\"mode\":\"sepia\"}", "{\"mode\":", "{}", "").forEach { content ->
            fs.write(file) { writeUtf8(content) }
            assertEquals(ThemeMode.LIGHT, ThemePreference(fs, directory).load(), content)
        }
    }
}
