package vault.ui.capture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import okio.Source
import vault.local.CaptureTarget
import vault.local.LocalValidationException
import vault.local.PendingCaptures
import vault.local.newLocalId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CaptureControllerTest {
    private val room = CaptureRequest(CaptureTarget.INSPECTION, "insp", "sala")
    private val kitchen = room.copy(roomId = "cozinha")
    private val dir: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / newLocalId("capture")
    private var readFails = false
    private val disk = object : ForwardingFileSystem(FileSystem.SYSTEM) {
        override fun source(file: Path): Source {
            if (readFails && file.name.endsWith(".jpg")) throw IOException("temporary read failure")
            return super.source(file)
        }
    }
    private val pending = PendingCaptures(disk, dir.toString())

    private val shots = mutableListOf<String>()
    private val filed = mutableListOf<String?>()
    private var cameraFailure: CaptureFailure? = null
    // Same complete JPEG scan and end marker as the startup recovery tests.
    private var jpeg = byteArrayOf(-1, -40, -1, -38, 0, 2, 17, 34, 51, -1, -39)
    private var refusal: Exception? = null

    // The platform camera leaves the shot at the path it was given.
    private val camera = object : PhotoCapture {
        override suspend fun capture(targetPath: String): CaptureResult {
            shots += targetPath
            disk.write(targetPath.toPath()) { write(jpeg) }
            cameraFailure?.let { return CaptureResult.Failure(it) }
            return CaptureResult.Photo(disk.read(targetPath.toPath()) { readByteArray() })
        }
    }
    private val controller = CaptureController(
        CoroutineScope(Dispatchers.Unconfined + Job()), camera, pending, NoLocationAccess, Dispatchers.Unconfined,
    ) { record, bytes ->
        refusal?.let { throw it }
        assertContentEquals(jpeg, bytes)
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
        cameraFailure = CaptureFailure.CANCELLED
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
    fun aReadFailureAfterTheCameraWritePreservesTheShotForRetry() {
        readFails = true
        controller.capture(room)
        assertEquals(room, assertIs<CaptureState.Failed>(state).unsaved)
        val record = pending.list().single()
        val path = shots.single().toPath()
        assertContentEquals(jpeg, FileSystem.SYSTEM.read(path) { readByteArray() })
        controller.retry()
        assertTrue(assertIs<CaptureState.Failed>(state).canRetry)
        assertEquals(0, controller.filed.value)
        readFails = false
        controller.retry()
        assertEquals(CaptureState.Saved(room, record.photoId), state)
        assertEquals(1, shots.size)
        assertEquals(1, controller.filed.value)
        assertTrue(pending.list().isEmpty())
        assertFalse(disk.exists(path))
    }

    @Test
    fun retryNeverFilesATruncatedPhoto() {
        jpeg = jpeg.copyOf(jpeg.size - 2)
        readFails = true
        controller.capture(room)
        readFails = false
        controller.retry()
        assertFalse(assertIs<CaptureState.Failed>(state).canRetry)
        assertTrue(filed.isEmpty())
        assertTrue(pending.list().isEmpty())
        assertFalse(disk.exists(shots.single().toPath()))
    }

    @Test
    fun closingOrDenyingTheCameraDiscardsEvenAFileLeftBehind() {
        for (failure in listOf(CaptureFailure.CANCELLED, CaptureFailure.PERMISSION_DENIED)) {
            cameraFailure = failure
            controller.capture(room)
            if (failure == CaptureFailure.CANCELLED) assertEquals(CaptureState.Idle, state)
            else assertFalse(assertIs<CaptureState.Failed>(state).canRetry)
            assertTrue(filed.isEmpty())
            assertTrue(pending.list().isEmpty())
            assertFalse(disk.exists(shots.last().toPath()))
        }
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
