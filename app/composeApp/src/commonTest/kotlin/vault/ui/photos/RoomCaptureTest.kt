package vault.ui.photos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import vault.local.CaptureTarget
import vault.local.ShotCategory
import vault.ui.capture.CaptureRequest
import vault.ui.capture.CaptureState

class RoomCaptureTest {
    private val guided = CaptureRequest(CaptureTarget.INSPECTION, "insp", "sala", ShotCategory.FLOOR)
    private val problem = CaptureRequest(CaptureTarget.INSPECTION, "insp", "sala", problem = true)

    private fun CaptureState.inSala() = forRoom("insp", "sala")

    @Test
    fun resultBelongsToTheRoomThatAskedForIt() {
        assertEquals(RoomCapture.None, CaptureState.Idle.inSala())
        assertEquals(RoomCapture.Saved("ev1", askProblem = false), CaptureState.Saved(guided, "ev1").inSala())
        assertEquals(RoomCapture.Saved("ev1", askProblem = true), CaptureState.Saved(problem, "ev1").inSala())
        assertEquals(RoomCapture.Failed, CaptureState.Failed(guided, "x").inSala())
        assertEquals(RoomCapture.None, CaptureState.Saved(guided, "ev1").forRoom("insp", "cozinha"))
        assertEquals(RoomCapture.None, CaptureState.Failed(guided, "x").forRoom("insp", "cozinha"))
        assertEquals(RoomCapture.None, CaptureState.Saved(guided, "ev1").forRoom("other", "sala"))
    }

    @Test
    fun oneCaptureBlocksEveryRoom() {
        assertEquals(RoomCapture.Busy, CaptureState.Taking(guided).inSala())
        assertEquals(RoomCapture.Busy, CaptureState.Taking(guided).forRoom("insp", "cozinha"))
    }

    @Test
    fun unsavedPhotoIsShownWhereItBelongsAndWhereTheNextOneWasAsked() {
        val kitchen = guided.copy(roomId = "cozinha")
        val waiting = CaptureState.Failed(request = kitchen, message = "x", unsaved = guided)
        assertTrue(waiting.concerns { it.isFor("insp", "sala") })
        assertTrue(waiting.concerns { it.isFor("insp", "cozinha") })
        assertTrue(waiting.concerns { it.isFor("insp") })
        assertFalse(waiting.concerns { it.isFor("insp", "banheiro") })
        assertFalse(CaptureState.Failed(kitchen, "x").concerns { it.isFor("insp", "sala") })
        assertFalse(CaptureState.Failed(guided.copy(target = CaptureTarget.OCCURRENCE), "x").concerns { it.isFor("insp") })
    }

    @Test
    fun savedPhotoIsShownOnceAndOnlyAProblemPhotoOpensTheSheet() {
        val state = RoomScreenState()
        state.onCapture(RoomCapture.Saved("ev1", askProblem = false))
        assertEquals("ev1", state.savedId)
        assertEquals("ev1", state.reveal)
        assertNull(state.problemPhoto)

        state.onCapture(RoomCapture.None)
        assertEquals("ev1", state.savedId)
        state.onCapture(RoomCapture.Busy)
        assertNull(state.savedId)

        state.onCapture(RoomCapture.Saved("ev2", askProblem = true))
        assertEquals("ev2", state.problemPhoto)
        assertNull(state.problemId)
    }

    @Test
    fun screenStateSurvivesTheProcess() {
        val state = RoomScreenState()
        state.onCapture(RoomCapture.Saved("ev1", askProblem = false))
        state.viewing = "ev3"
        state.openProblem("ev2", "find1")
        val restored = RoomScreenState().restore(state.save())
        assertEquals(state.save(), restored.save())
        assertEquals("find1", restored.problemId)
        assertNull(restored.viewingEntry)
    }
}
