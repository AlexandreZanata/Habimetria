package vault.drive

import okio.FileNotFoundException
import okio.FileSystem
import okio.HashingSource
import okio.Path
import okio.Path.Companion.toPath
import okio.blackholeSink
import okio.buffer
import okio.use
import vault.local.LocalSession
import vault.local.REPORT_READY
import vault.local.manifestSnapshot

// The PDF or a photo on the phone does not match its record.
internal class DriveSourceException(val problem: DriveProblem) : Exception("Google Drive: $problem")

// The phone's side of a sending. Only reads, and holds no lock: a finished
// Report and its originals never change, they can only be deleted.
internal class DriveSources(private val session: LocalSession, private val fs: FileSystem) {
    // Null when the Report was deleted.
    suspend fun plan(report: DriveReport, contents: DriveContents): DrivePlan? {
        val row = ready(report) ?: return null
        val manifest = session.db.manifestDao().get(row.manifestId) ?: return null
        return try {
            drivePlan(manifestSnapshot(manifest), row, contents)
        } catch (_: Exception) {
            throw DriveSourceException(DriveProblem.FILE_ALTERED)
        }
    }

    suspend fun exists(report: DriveReport): Boolean = ready(report) != null

    suspend fun inspectionExists(inspectionId: String): Boolean = session.db.inspectionDao().get(inspectionId) != null

    // The same guarantee as before sharing, measured on what will leave.
    suspend fun checked(report: DriveReport, file: PlannedFile): DriveUpload {
        val path = (if (file.photoId == null) session.reports.pdfPath(report.reportId) else session.originals.originalPath(file.photoId)).toPath()
        val upload = try {
            measured(path, file)
        } catch (_: FileNotFoundException) {
            throw DriveSourceException(DriveProblem.FILE_MISSING)
        }
        val intact = upload.sha256 == file.sha256 && (file.photoId != null || session.reports.recordsIntact(report.reportId))
        if (!intact) throw DriveSourceException(DriveProblem.FILE_ALTERED)
        return upload
    }

    private suspend fun ready(report: DriveReport) = session.db.reportDao().get(report.reportId)
        ?.takeIf { it.inspectionId == report.inspectionId && it.status == REPORT_READY && it.pdfSha256 != null }

    // One pass over the file gives both digests.
    private fun measured(path: Path, file: PlannedFile): DriveUpload {
        val sha256 = HashingSource.sha256(fs.source(path))
        val md5 = HashingSource.md5(sha256)
        val size = md5.buffer().use { it.readAll(blackholeSink()) }
        return DriveUpload(fs, path, file.mime, size, sha256.hash.hex(), md5.hash.hex())
    }
}
