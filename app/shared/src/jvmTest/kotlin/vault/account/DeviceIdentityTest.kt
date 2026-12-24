package vault.account

import java.nio.file.Files
import kotlin.test.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

class DeviceIdentityTest {
    private val fs = FileSystem.SYSTEM
    private fun fixture(block: suspend (file: Path, open: () -> DeviceIdentity) -> Unit) = runTest {
        val dir = Files.createTempDirectory("device-identity-").toString().toPath()
        val file = dir / "account-main" / "device-id"
        try { block(file) { DeviceIdentity(fs, file) { fs.createDirectories(file.parent!!) } } }
        finally { fs.deleteRecursively(dir) }
    }
    @Test fun theIdIsRandomAndTheSameAfterARestart() = fixture { file, open ->
        val id = open().id()
        assertTrue(ID.matches(id))
        assertEquals(id, open().id())
        assertEquals(id, fs.read(file) { readUtf8() })
        assertEquals(listOf(file), fs.list(file.parent!!))
    }
    @Test fun entriesAtTheSameTimeShareOneId() = fixture { _, open ->
        val ids = coroutineScope { List(10) { async { open().id() } }.awaitAll() }
        assertEquals(1, ids.toSet().size)
    }
    @Test fun aCorruptFileIsReplaced() = fixture { file, open ->
        var known = open().id()
        val corrupt = listOf(
            byteArrayOf(), ByteArray(36), ByteArray(36) { -1 }, ByteArray(100_000) { 'a'.code.toByte() },
            "X$known".take(36).encodeToByteArray(), known.encodeToByteArray() + 10,
        )
        for (bytes in corrupt) {
            fs.write(file) { write(bytes) }
            val id = open().id()
            assertTrue(ID.matches(id)); assertNotEquals(known, id)
            assertEquals(id, open().id())
            known = id
        }
    }
    @Test fun eraseLeavesNothingAndTheNextIdIsAnother() = fixture { file, open ->
        val id = open().id()
        fs.write(file.parent!! / "device-id.pending") { writeUtf8("left by a crash") }
        open().erase()
        assertEquals(emptyList(), fs.list(file.parent!!))
        open().erase()
        assertNotEquals(id, open().id())
    }
    @Test fun aFolderThatCannotBeUsedIsAStorageFailure() = runTest {
        val identity = DeviceIdentity(fs, "/nonexistent-account-folder/device-id".toPath()) { throw IOException("disk full") }
        assertEquals("storage_unavailable", assertFailsWith<SessionFailure> { identity.id() }.code)
    }
}
