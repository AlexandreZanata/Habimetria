package vault.ui.property

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.PREVIEW_MAX_EDGE
import vault.local.platformScaler
import vault.ui.AppContainer

private const val MAX_PICKED_BYTES = 50L * 1024 * 1024

// Counts cover changes in this process. A new cover replaces the file
// under the same path, so this is what tells open screens to read it again.
internal object CoverRevision {
    val value = MutableStateFlow(0)
}

internal enum class CoverOutcome { CHANGED, CANCELLED, UNUSABLE }

// Copies one image of the gallery as the cover, reduced to screen size.
// Runs in the application scope: rotating the phone while the gallery is
// open recreates the screen, and the choice must still arrive. The camera
// is not offered here because a shot interrupted by the system could not be
// filed for a Property; see PendingCaptures.
internal suspend fun AppContainer.chooseCover(propertyId: String): CoverOutcome = scope.async {
    try {
        val picked = files.pick("image/*", MAX_PICKED_BYTES) ?: return@async CoverOutcome.CANCELLED
        val copy = picked.path.toPath()
        withContext(Dispatchers.Default) {
            try {
                val bytes = FileSystem.SYSTEM.read(copy) { readByteArray() }
                val path = session.propertyCovers.saveCover(propertyId, platformScaler().scaleJpeg(bytes, PREVIEW_MAX_EDGE))
                session.repository.setPropertyPhoto(propertyId, path)
            } finally {
                FileSystem.SYSTEM.delete(copy, mustExist = false)
            }
        }
        CoverRevision.value.update { it + 1 }
        CoverOutcome.CHANGED
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        CoverOutcome.UNUSABLE
    }
}.await()

internal suspend fun AppContainer.removeCover(propertyId: String) {
    withContext(Dispatchers.Default) {
        session.repository.setPropertyPhoto(propertyId, null)
        session.propertyCovers.deleteCover(propertyId)
    }
    CoverRevision.value.update { it + 1 }
}
