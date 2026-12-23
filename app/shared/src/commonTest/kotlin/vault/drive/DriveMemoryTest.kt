package vault.drive

import io.ktor.client.HttpClient
import io.ktor.utils.io.readAvailable
import io.ktor.utils.io.writer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.Source
import okio.Timeout
import vault.local.LocalSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LARGEST = 50L * 1024 * 1024

class DriveMemoryTest {
    @Test fun aLargePhotoIsNeverWholeInMemory() = runTest {
        val disk = LargeFile()
        val body = DriveUploadBody(DriveUpload(disk, "photo".toPath(), "image/jpeg", LARGEST, "", ""))
        val channel = writer(Dispatchers.Default) { body.writeTo(channel) }.channel
        val piece = ByteArray(64 * 1024)
        var sent = 0L
        var ahead = 0L
        while (true) {
            val count = channel.readAvailable(piece)
            if (count < 0) break
            ahead = maxOf(ahead, disk.read - sent)
            sent += count
        }
        assertEquals(LARGEST, sent)
        // Ktor itself keeps up to 1 MB in each of its buffers between the
        // disk and the network, and how full they get depends on the threads.
        assertTrue(ahead < 8 * 1024 * 1024, "$ahead bytes waiting")
    }

    // Checking a Report before sharing reads all its originals whole. Here
    // that would happen again in every run, with the app closed.
    @Test fun thePdfLeavesWithoutReadingThePhotos() = driveTest { f ->
        f.save(DriveContents.PDF)
        val disk = Opened()
        val session = LocalSession(f.session.db, f.session.filesDir, f.session.syncMode, disk)
        val http = DriveHttp { HttpClient(f.google.engine) { driveTransport() } }
        val drive = GoogleDriveExport(session, f.access, f.schedule, http, disk) { }
        assertEquals(DriveRun.DONE, drive.run())
        assertEquals(emptyList(), disk.names.filter { it.endsWith(".bin") })
        assertEquals(2, disk.names.count { it.endsWith(".pdf") }, "measured once and sent once")
    }
}

private class LargeFile : ForwardingFileSystem(FileSystem.SYSTEM) {
    var read = 0L
        private set

    override fun source(file: Path): Source = object : Source {
        override fun read(sink: Buffer, byteCount: Long): Long {
            if (read == LARGEST) return -1
            val count = minOf(byteCount, LARGEST - read)
            sink.write(ByteArray(count.toInt()))
            read += count
            return count
        }

        override fun timeout(): Timeout = Timeout.NONE
        override fun close() = Unit
    }
}

private class Opened : ForwardingFileSystem(FileSystem.SYSTEM) {
    val names = mutableListOf<String>()

    override fun source(file: Path): Source = super.source(file).also { names += file.name }
}
