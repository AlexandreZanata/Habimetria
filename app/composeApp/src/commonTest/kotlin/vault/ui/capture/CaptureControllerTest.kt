package vault.ui.capture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import vault.local.CaptureTarget
import vault.local.LocalValidationException
import vault.local.PendingCaptures
import vault.local.newLocalId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CaptureControllerTest {
    private val room = CaptureRequest(CaptureTarget.INSPECTION, "insp", "sala")
    private val kitchen = room.copy(roomId = "cozinha")
    private val dir: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / newLocalId("capture")
    private val pending = PendingCaptures(FileSystem.SYSTEM, dir.toString())

    private val shots = mutableListOf<String>()
    private val filed = mutableListOf<String?>()
    private var closesCamera = false
    private var refusal: Exception? = null

    // The platform camera leaves the shot at the path it was given.
    private val camera = object : PhotoCapture {
        override suspend fun capture(targetPath: String): CaptureResult {
            shots += targetPath
            if (closesCamera) return CaptureResult.Failure(CaptureFailure.CANCELLED)
            val bytes = "photo".encodeToByteArray()
            FileSystem.SYSTEM.write(targetPath.toPath()) { write(bytes) }
            return CaptureResult.Photo(bytes)
        }
    }
    private val controller = CaptureController(
        CoroutineScope(Dispatchers.Unconfined + Job()), camera, pending, NoLocationAccess, Dispatchers.Unconfined,
    ) { record, _ ->
        refusal?.let { throw it }
        filed += record.roomId
        pending.finish(record.photoId)
    }
    private val state get() = controller.state.value

    @AfterTest
    fun clean() = FileSystem.SYSTEM.deleteRecursively(dir, mustExist = false)

    @Test
    fun unavailableCameraDoesNotAssumeAnExternalCameraApp() {
        assertEquals("A câmera não está disponível neste dispositivo.", captureMessage(CaptureFailure.NO_CAMERA))
    }

    @Test
    fun aFiledPhotoIsAnnouncedAndCounted() {
        controller.capture(room)
        assertEquals(room, assertIs<CaptureState.Saved>(state).request)
        assertEquals(1, controller.filed.value)
        controller.acknowledge()
        assertEquals(CaptureState.Idle, state)
    }

    @Test
    fun anUnsavedPhotoIsFiledBeforeTheNextOneIsTaken() {
        refusal = IllegalStateException("disk full")
        controller.capture(room)
        assertEquals(room, assertIs<CaptureState.Failed>(state).unsaved)

        controller.capture(kitchen)
        val blocked = assertIs<CaptureState.Failed>(state)
        assertEquals(kitchen, blocked.request)
        assertEquals(room, blocked.unsaved)
        assertEquals(1, shots.size)

        refusal = null
        controller.capture(kitchen)
        assertEquals(listOf<String?>("sala", "cozinha"), filed)
        assertEquals(kitchen, assertIs<CaptureState.Saved>(state).request)
        assertTrue(pending.list().isEmpty())
    }

    @Test
    fun closingTheCameraStillCountsTheOlderPhoto() {
        refusal = IllegalStateException("disk full")
        controller.capture(room)
        refusal = null
        closesCamera = true
        controller.capture(kitchen)
        assertEquals(CaptureState.Idle, state)
        assertEquals(1, controller.filed.value)
    }

    @Test
    fun retryFilesTheSameShot() {
        refusal = IllegalStateException("disk full")
        controller.capture(room)
        controller.retry()
        assertTrue(assertIs<CaptureState.Failed>(state).canRetry)
        refusal = null
        controller.retry()
        assertIs<CaptureState.Saved>(state)
        assertEquals(1, shots.size)
    }

    @Test
    fun aRefusalIsFinalAndDoesNotBlockTheNextPhoto() {
        refusal = LocalValidationException("room not found")
        controller.capture(room)
        val refused = assertIs<CaptureState.Failed>(state)
        assertFalse(refused.canRetry)
        assertNull(refused.unsaved)
        refusal = null
        controller.capture(kitchen)
        assertEquals(listOf<String?>("cozinha"), filed)
    }
}
