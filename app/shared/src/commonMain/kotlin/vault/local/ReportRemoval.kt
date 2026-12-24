package vault.local

import okio.FileSystem
import okio.Path.Companion.toPath

internal val REPORT_FOLDERS = listOf("reports", "packages", "declarations")

// Every file one Report leaves on this device: PDF, receipt, copies signed
// outside the app, timestamp token, declarations and the exported package.
// Callers commit the row removal first and hold reportArtifactLock.
internal class ReportRemoval(private val filesDir: String, private val fs: FileSystem) {
    fun deleteFiles(reportId: String) {
        for (folder in REPORT_FOLDERS) {
            fs.listOrNull("$filesDir/vault/$folder".toPath()).orEmpty()
                .filter { reportIdOf(it.name) == reportId }
                .forEach { path -> cleanAfterCommit { fs.deleteRecursively(path) } }
        }
    }
}

// Artifact names are the Report id plus a fixed suffix: `<id>.pdf`,
// `<id>-receipt.json`, `<id>-external-pades.pdf`, `<id>.zip`, or the bare
// id for folders. Interrupted writes only add `.tmp` and the like.
internal fun reportIdOf(fileName: String): String =
    fileName.substringBefore('.').substringBefore("-external-").removeSuffix("-receipt")
