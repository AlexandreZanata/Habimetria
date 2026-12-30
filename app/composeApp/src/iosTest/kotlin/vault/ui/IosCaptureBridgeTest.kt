package vault.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import okio.Path.Companion.toPath
import vault.local.newLocalId
import vault.ui.capture.CaptureFailure
import vault.ui.capture.CaptureResult
import vault.ui.capture.IosCamera
import vault.ui.capture.IosCameraReply
import vault.ui.capture.IosPhotoCapture
import vault.ui.files.IosFilePicker
import vault.ui.files.IosFileSource
import vault.ui.files.IosPickerReply
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class IosCaptureBridgeTest {
    private val fs = FileSystem.SYSTEM
    private val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / newLocalId("ios-capture")
    private val target = dir / "photo.jpg"

    @BeforeTest
    fun start() {
        fs.createDirectories(dir)
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun finish() {
        Dispatchers.resetMain()
        fs.deleteRecursively(dir)
    }

    private fun camera(answer: (IosCameraReply) -> Unit) = IosPhotoCapture(object : IosCamera {
        override fun present(targetPath: String, reply: IosCameraReply) {
            assertEquals(target.toString(), targetPath)
            answer(reply)
        }
    })

    @Test
    fun savedJpegSurvivesUntilTheSharedStoreCommits() = runTest {
        val bytes = byteArrayOf(-1, -40, 12, 13, -1, -39)
        val capture = camera {
            fs.write(target) { write(bytes) }
            it.saved()
        }.capture(target.toString())
        assertContentEquals(bytes, assertIs<CaptureResult.Photo>(capture).bytes)
        assertContentEquals(bytes, fs.read(target) { readByteArray() })
    }

    @Test
    fun closingRefusingAndFailingStayDistinct() = runTest {
        assertEquals(CaptureResult.Failure(CaptureFailure.CANCELLED), camera { it.cancelled() }.capture(target.toString()))
        assertEquals(CaptureResult.Failure(CaptureFailure.PERMISSION_DENIED), camera { it.denied() }.capture(target.toString()))
        assertEquals(CaptureResult.Failure(CaptureFailure.NO_CAMERA), camera { it.unavailable() }.capture(target.toString()))
        assertEquals(CaptureResult.Failure(CaptureFailure.FAILED), camera { it.failed() }.capture(target.toString()))
        assertFalse(fs.exists(target))
    }

    @Test
    fun pickerChecksSizeIndependentlyAndCleansPartialCopies() = runTest {
        var answer: (IosPickerReply) -> Unit = { it.picked("Fachada.jpg") }
        val source = object : IosFileSource {
            override fun pick(mime: String, maxBytes: Long, targetPath: String, reply: IosPickerReply) {
                assertEquals("image/*", mime)
                fs.write(targetPath.toPath()) { writeUtf8("data") }
                answer(reply)
            }
        }
        val picker = IosFilePicker(source, dir.toString())
        val picked = assertNotNull(picker.pick("image/*", 4L))
        assertEquals("Fachada.jpg", picked.name)
        assertEquals("data", fs.read(picked.path.toPath()) { readUtf8() })
        fs.delete(picked.path.toPath())
        assertFailsWith<IllegalArgumentException> { picker.pick("image/*", 3L) }
        answer = { it.cancelled() }
        assertNull(picker.pick("image/*", 4L))
        assertTrue(fs.list(dir / "vault" / "picked").isEmpty())
    }
}
