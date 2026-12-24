package vault.ui.concluded

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.documents.PDF_MIME
import vault.local.LocalSession
import vault.local.ResponsibilityDocument
import vault.local.ResponsibilityDocuments
import vault.ui.AppContainer

// Other apps can only be given files from the exports folder, so the
// attached ART/RRT is checked and copied there first. Named after the
// Report, the copy is deleted with it, or swept when there is none.
internal suspend fun shareResponsibility(
    container: AppContainer,
    document: ResponsibilityDocument,
    reportId: String?,
    fileName: String,
) {
    val path = withContext(Dispatchers.Default) { container.session.responsibilityCopy(document, reportId ?: document.id) }
    container.documents.share(path, PDF_MIME, fileName)
}

private fun LocalSession.responsibilityCopy(document: ResponsibilityDocument, owner: String): String {
    val bytes = ResponsibilityDocuments(filesDir).verified(document)
    val target = "$filesDir/vault/packages/$owner.responsibility.pdf".toPath()
    val staged = "$target.tmp".toPath()
    val fs = FileSystem.SYSTEM
    fs.createDirectories(target.parent!!)
    fs.write(staged) { write(bytes) }
    fs.atomicMove(staged, target)
    return target.toString()
}
