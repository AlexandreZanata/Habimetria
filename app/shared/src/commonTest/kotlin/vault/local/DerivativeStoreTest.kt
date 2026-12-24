package vault.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.ForwardingSink
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.Sink
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Smallest structure a reader accepts: start, scan header, data, end.
private fun tinyJpeg(maxEdge: Int): ByteArray =
    byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xDA.toByte(), 0, 2) +
        "scaled-$maxEdge".encodeToByteArray() + byteArrayOf(0xFF.toByte(), 0xD9.toByte())

private class FakeScaler : ImageScaler {
    var calls = 0
    var broken = false
    override fun scaleJpeg(bytes: ByteArray, maxEdge: Int): ByteArray {
        calls++
        if (broken) throw LocalStoreException("undecodable image")
        return tinyJpeg(maxEdge)
    }
}

private var derivativeSeq = 0

private fun derivativeDir(): String {
    derivativeSeq++
    val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY.resolve("vault-deriv-$derivativeSeq").toString()
    FileSystem.SYSTEM.deleteRecursively(dir.toPath())
    FileSystem.SYSTEM.createDirectories("$dir/vault/derivatives".toPath())
    return dir
}

private fun bytesAt(path: String): ByteArray = FileSystem.SYSTEM.read(path.toPath()) { readByteArray() }

class DerivativeStoreTest {
    private val original = "original-bytes".encodeToByteArray()

    @Test
    fun writesBothDerivativesOnce() {
        val scaler = FakeScaler()
        val dir = derivativeDir()
        val store = DerivativeStore(FileSystem.SYSTEM, dir, scaler)
        assertFalse(store.hasDerivatives("e1"))

        store.ensureDerivatives("e1", original)
        assertTrue(store.hasDerivatives("e1"))
        assertEquals(2, scaler.calls)
        assertContentEquals(tinyJpeg(THUMB_MAX_EDGE), bytesAt(store.thumbPath("e1")))
        assertContentEquals(tinyJpeg(PREVIEW_MAX_EDGE), bytesAt(store.previewPath("e1")))

        // Idempotent: second call leaves files untouched.
        store.ensureDerivatives("e1", original)
        assertEquals(2, scaler.calls)
        assertEquals(2, FileSystem.SYSTEM.list("$dir/vault/derivatives".toPath()).size)
    }

    @Test
    fun emptyAndTruncatedFilesAreRebuilt() {
        val scaler = FakeScaler()
        val dir = derivativeDir()
        val store = DerivativeStore(FileSystem.SYSTEM, dir, scaler)
        FileSystem.SYSTEM.write(store.thumbPath("e1").toPath()) { }
        FileSystem.SYSTEM.write(store.previewPath("e1").toPath()) { write(tinyJpeg(PREVIEW_MAX_EDGE).copyOf(9)) }
        FileSystem.SYSTEM.write("$dir/photo.bin".toPath()) { write(original) }
        assertFalse(store.hasDerivatives("e1"))

        assertEquals(store.thumbPath("e1"), store.ensureForDisplay("e1", "$dir/photo.bin"))
        assertTrue(store.hasDerivatives("e1"))
    }

    @Test
    fun brokenThumbNeverHidesTheOriginal() {
        val scaler = FakeScaler().apply { broken = true }
        val dir = derivativeDir()
        val store = DerivativeStore(FileSystem.SYSTEM, dir, scaler)
        FileSystem.SYSTEM.write(store.thumbPath("e1").toPath()) { }
        FileSystem.SYSTEM.write("$dir/photo.bin".toPath()) { write(original) }
        assertEquals("$dir/photo.bin", store.ensureForDisplay("e1", "$dir/photo.bin"))
    }

    @Test
    fun interruptedWriteLeavesNothingUnderTheFinalName() {
        val dir = derivativeDir()
        val dying = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun sink(file: Path, mustCreate: Boolean): Sink =
                object : ForwardingSink(super.sink(file, mustCreate)) {
                    override fun write(source: Buffer, byteCount: Long) {
                        super.write(source, 4)
                        throw IOException("no space left on device")
                    }
                }
        }
        val store = DerivativeStore(dying, dir, FakeScaler())
        assertFailsWith<IOException> { store.ensureDerivatives("e1", original) }
        assertFalse(FileSystem.SYSTEM.exists(store.thumbPath("e1").toPath()))
        // The leftover belongs to the photo and goes with it.
        DerivativeStore(FileSystem.SYSTEM, dir, FakeScaler()).deleteDerivatives("e1")
        assertEquals(emptyList(), FileSystem.SYSTEM.list("$dir/vault/derivatives".toPath()))
    }

    @Test
    fun simultaneousReadersOfSeparateStoresDecodeOnce() = runTest {
        val scaler = FakeScaler()
        val dir = derivativeDir()
        FileSystem.SYSTEM.write("$dir/photo.bin".toPath()) { write(original) }
        val shown = withContext(Dispatchers.Default) {
            List(8) {
                async {
                    val path = DerivativeStore(FileSystem.SYSTEM, dir, scaler).ensureForDisplay("e1", "$dir/photo.bin")
                    bytesAt(path)
                }
            }.awaitAll()
        }
        shown.forEach { assertContentEquals(tinyJpeg(THUMB_MAX_EDGE), it) }
        assertEquals(2, scaler.calls)
    }

    @Test
    fun platformScalerOutputCountsAsComplete() {
        val dir = derivativeDir()
        val store = DerivativeStore(FileSystem.SYSTEM, dir, platformScaler())
        store.ensureDerivatives("e1", pdfTestPhoto())
        assertTrue(store.hasDerivatives("e1"))
    }
}
