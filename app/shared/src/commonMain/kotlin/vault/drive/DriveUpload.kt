package vault.drive

import io.ktor.http.ContentType
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import okio.Buffer
import okio.EOFException
import okio.FileSystem
import okio.Path
import okio.use

private const val PIECE_BYTES = 64L * 1024

// One file of the phone, already checked against its record.
internal class DriveUpload(
    val fs: FileSystem,
    val path: Path,
    val mime: String,
    val size: Long,
    val sha256: String,
    val md5: String,
)

// Read from disk while it is sent: a file is never whole in memory.
internal class DriveUploadBody(private val file: DriveUpload) : OutgoingContent.WriteChannelContent() {
    override val contentLength: Long get() = file.size
    override val contentType: ContentType = ContentType.parse(file.mime)

    override suspend fun writeTo(channel: ByteWriteChannel) {
        file.fs.source(file.path).use { source ->
            val piece = Buffer()
            var left = file.size
            while (left > 0) {
                val read = source.read(piece, minOf(left, PIECE_BYTES))
                if (read < 0) throw EOFException("file became shorter")
                channel.writeFully(piece.readByteArray())
                left -= read
            }
        }
    }
}
