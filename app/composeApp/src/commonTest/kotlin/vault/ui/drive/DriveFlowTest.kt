package vault.ui.drive

import vault.drive.DriveConnection
import vault.drive.DriveContents
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DriveFlowTest {
    private val asked = startDriveFlow(DriveIntent.SAVE, connected = false, id = "f1")
    private val waiting = asked.copy(step = DriveStep.WAITING_GOOGLE)

    private fun answered(answer: DriveConnection?) = DriveRequest("f1", answer)

    @Test
    fun theExplanationComesFirstOnlyWithoutAConnection() {
        assertEquals(DriveStep.EXPLAINING, asked.step)
        assertEquals(DriveStep.CONNECTED, startDriveFlow(DriveIntent.SAVE, connected = true).step)
        assertEquals(DriveStep.CONNECTED, startDriveFlow(DriveIntent.ADD_PHOTOS, connected = true).step)
        assertEquals(DriveStep.EXPLAINING, startDriveFlow(DriveIntent.RECONNECT, connected = true).step)
    }

    @Test
    fun afterTheAnswerTheUserIsAskedWhatToSave() {
        assertEquals(waiting, asked.follow(answered(null), connected = false))
        assertEquals(DriveStep.CONNECTED, waiting.follow(answered(DriveConnection.CONNECTED), connected = false).step)
        listOf(DriveConnection.REFUSED, DriveConnection.NOT_ENABLED, DriveConnection.UNREACHABLE).forEach {
            assertEquals(DriveStep.EXPLAINING, waiting.follow(answered(it), connected = false).step)
        }
    }

    @Test
    fun theIntentSurvivesTheEndOfTheProcess() {
        DriveIntent.entries.forEach { intent ->
            val flow = waiting.copy(intent = intent)
            val restored = driveFlowFrom(flow.toSaved())!!
            assertEquals(flow, restored)
            // Nothing of the request is left in the new process.
            val reopened = restored.follow(null, connected = false)
            assertEquals(DriveStep.INTERRUPTED, reopened.step)
            assertEquals(reopened, reopened.follow(null, connected = false))
            assertEquals(flow.copy(step = DriveStep.CONNECTED), reopened.follow(answered(DriveConnection.CONNECTED), connected = true))
        }
        assertEquals(DriveStep.CONNECTED, waiting.follow(null, connected = true).step)
    }

    @Test
    fun aLostPermissionIsNotTakenForAConnection() {
        val lost = waiting.copy(intent = DriveIntent.RECONNECT)
        assertEquals(DriveStep.INTERRUPTED, lost.follow(null, connected = true).step)
        assertEquals(DriveStep.CONNECTED, lost.follow(answered(DriveConnection.CONNECTED), connected = true).step)
    }

    @Test
    fun theAnswerToAnotherScreenIsNotThisOnes() {
        assertEquals(asked, asked.follow(DriveRequest("ajustes", DriveConnection.REFUSED), connected = false))
        val chosen = asked.copy(step = DriveStep.CONNECTED)
        assertEquals(chosen, chosen.follow(null, connected = false))
    }

    @Test
    fun aClosedOrUnreadableFlowOpensNothing() {
        assertNull(driveFlowFrom((null as DriveFlow?).toSaved()))
        assertNull(driveFlowFrom(listOf("f1", "SAVE")))
        assertNull(driveFlowFrom(listOf("f1", "OTHER", "EXPLAINING")))
        assertNull(driveFlowFrom(listOf("f1", "SAVE", "OTHER")))
    }

    @Test
    fun theSheetAsksOnlyWhereThereIsAChoice() {
        val choosing = asked.copy(step = DriveStep.CONNECTED)
        val title = { flow: DriveFlow, photos: Int -> sheetTitle(flow, offeredContents(flow.intent, photos)) }
        assertEquals(DriveStrings.chooseTitle, title(choosing, 24))
        assertEquals(DriveStrings.save, title(choosing, 0))
        assertEquals(DriveStrings.save, title(asked, 24))
        assertEquals(DriveStrings.addPhotos, title(choosing.copy(intent = DriveIntent.ADD_PHOTOS), 24))
    }

    @Test
    fun theLastChoiceComesSelected() {
        val both = offeredContents(DriveIntent.SAVE, photos = 24)
        assertEquals(DriveContents.entries.toList(), both)
        assertEquals(DriveContents.PDF_AND_PHOTOS, selectedContents(both, null, DriveContents.PDF_AND_PHOTOS))
        assertEquals(DriveContents.PDF, selectedContents(both, DriveContents.PDF, DriveContents.PDF_AND_PHOTOS))
        val later = offeredContents(DriveIntent.ADD_PHOTOS, photos = 24)
        assertEquals(DriveContents.PDF_AND_PHOTOS, selectedContents(later, null, DriveContents.PDF))
        val without = offeredContents(DriveIntent.SAVE, photos = 0)
        assertEquals(DriveContents.PDF, selectedContents(without, null, DriveContents.PDF_AND_PHOTOS))
    }
}
