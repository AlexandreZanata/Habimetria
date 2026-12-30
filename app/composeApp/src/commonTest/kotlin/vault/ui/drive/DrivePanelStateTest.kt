package vault.ui.drive

import vault.drive.DriveContents
import vault.drive.DriveCopy
import vault.drive.DriveProblem
import vault.ui.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DrivePanelStateTest {
    private val saved = DriveCopy.Saved(DriveContents.PDF, "2026-12-23T17:30:00Z", "https://drive.google.com/x")

    private fun panel(copy: DriveCopy, otherFiles: Boolean = false, photos: Int = 24) =
        drivePanelState(copy, otherFiles, photos, offsetMinutes = -180)

    @Test
    fun beforeSavingItOffersToSave() {
        val state = panel(DriveCopy.None)
        assertEquals("Guarde este relatório também no seu Google Drive.", state.status)
        assertEquals("Salvar no Google Drive", driveActionLabel(state.action!!))
    }

    @Test
    fun waitingSaysWhatItWaitsFor() {
        assertEquals("Na fila. Será enviado quando houver conexão com o Google.", panel(DriveCopy.Waiting(DriveContents.PDF, wifiOnly = false)).status)
        val wifi = panel(DriveCopy.Waiting(DriveContents.PDF, wifiOnly = true))
        assertEquals("Na fila. Será enviado quando houver Wi-Fi.", wifi.status)
        assertEquals("Cancelar envio", driveActionLabel(wifi.action!!))
    }

    @Test
    fun sendingCountsFilesWithoutAnnouncingEachOne() {
        val third = panel(DriveCopy.Sending(DriveContents.PDF_AND_PHOTOS, 2, 24))
        assertEquals("Enviando 3 de 24", third.count)
        assertEquals(2 / 24f, third.progress)
        assertEquals(third.status, panel(DriveCopy.Sending(DriveContents.PDF_AND_PHOTOS, 3, 24)).status)
        assertEquals(DriveAction.CANCEL, third.action)
        assertEquals("Enviando 24 de 24", panel(DriveCopy.Sending(DriveContents.PDF_AND_PHOTOS, 24, 24)).count)
        assertNull(panel(DriveCopy.Sending(DriveContents.PDF, 0, 1)).progress)
    }

    @Test
    fun savedSaysWhenAndOpensIt() {
        val state = panel(saved)
        assertEquals("Salvo no Google Drive em 23/12/2026 às 14:30", state.status)
        assertEquals("Abrir no Google Drive", driveActionLabel(state.action!!))
        assertNull(panel(saved.copy(link = null)).action)
        assertEquals("Salvo no Google Drive", panel(saved.copy(savedAt = "?")).status)
    }

    @Test
    fun photosAreOfferedLaterOnlyWhenTheyAreMissing() {
        assertTrue(panel(saved).offersPhotos)
        assertFalse(panel(saved, photos = 0).offersPhotos)
        assertFalse(panel(saved.copy(contents = DriveContents.PDF_AND_PHOTOS)).offersPhotos)
        assertFalse(panel(DriveCopy.None).offersPhotos)
    }

    // A new version of the PDF has its own copy, which starts as None even
    // when the version before it is in the Drive.
    @Test
    fun anotherVersionInTheDriveIsNotThisOne() {
        val state = panel(DriveCopy.None, otherFiles = true)
        assertEquals(DriveMood.OFFER, state.mood)
        assertEquals(DriveAction.SAVE, state.action)
        assertEquals(DriveStrings.otherFiles, state.detail)
        assertFalse("Salvo" in state.status)
    }

    @Test
    fun onlyAConfirmedCopyIsCalledSaved() {
        val others = listOf(
            DriveCopy.None, DriveCopy.Waiting(DriveContents.PDF, false), DriveCopy.Sending(DriveContents.PDF, 1, 1),
        ) + DriveProblem.entries.map { DriveCopy.Stopped(DriveContents.PDF, it) }
        others.map { panel(it) }.forEach {
            assertFalse(it.mood == DriveMood.SAVED || it.status.startsWith("Salvo"), it.status)
        }
    }

    @Test
    fun everyStopSaysWhyAndHasOneAction() {
        DriveContents.entries.forEach { contents ->
            val states = DriveProblem.entries.map { panel(DriveCopy.Stopped(contents, it)) }
            states.forEach { assertTrue(it.detail!!.length > 40 && it.action != null, it.detail) }
            assertEquals(states.size, states.map { it.detail }.distinct().size)
        }
        val stop = { problem: DriveProblem -> driveActionLabel(panel(DriveCopy.Stopped(DriveContents.PDF, problem)).action!!) }
        assertEquals("Conectar de novo", stop(DriveProblem.RECONNECT))
        assertEquals(Strings.tryAgain, stop(DriveProblem.DRIVE_FULL))
    }

    @Test
    fun aChangedAccountNeedsASeparateConfirmationForEachReportWithoutAnotherLogin() {
        val pdf = DriveCopy.Stopped(DriveContents.PDF, DriveProblem.RECONNECT, needsConfirmation = true)
        val first = panel(pdf)
        assertEquals(DriveAction.CONFIRM, first.action)
        assertTrue(first.offersCancel)
        assertEquals("A Conta do Google mudou. Confirme o envio do PDF para a nova conta.", first.detail)
        val second = drivePanelState(pdf.copy(contents = DriveContents.PDF_AND_PHOTOS), false, 3, -180, "bia@example.test")
        assertEquals(DriveAction.CONFIRM, second.action)
        assertEquals("Confirmar envio", driveActionLabel(second.action!!))
        assertEquals("A Conta do Google mudou. Confirme o envio do PDF e das fotos originais para bia@example.test.", second.detail)
        assertTrue(second.offersCancel)
        assertEquals(DriveAction.RECONNECT, panel(pdf.copy(needsConfirmation = false)).action)
    }

    // A problem nobody will solve, such as a full Drive, must not stay on
    // the page for good.
    @Test
    fun onlyAStoppedSendingCanBeGivenUpBesideItsAction() {
        DriveProblem.entries.forEach { assertTrue(panel(DriveCopy.Stopped(DriveContents.PDF_AND_PHOTOS, it)).offersCancel) }
        listOf(DriveCopy.None, saved, DriveCopy.Waiting(DriveContents.PDF, false), DriveCopy.Sending(DriveContents.PDF, 0, 1)).forEach {
            assertFalse(panel(it).offersCancel)
        }
    }

    // Trying the same file again cannot help.
    @Test
    fun aDamagedFileIsNeverOfferedAgain() {
        listOf(DriveProblem.FILE_ALTERED, DriveProblem.FILE_MISSING).forEach {
            assertEquals(DriveAction.VERIFY, problemAdvice(it, DriveContents.PDF).action)
            assertEquals(DriveAction.SAVE_PDF_ONLY, problemAdvice(it, DriveContents.PDF_AND_PHOTOS).action)
        }
    }
}
