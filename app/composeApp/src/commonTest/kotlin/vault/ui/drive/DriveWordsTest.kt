package vault.ui.drive

import vault.drive.DriveConnection
import vault.drive.DriveContents
import vault.drive.DriveProblem
import vault.ui.home.HomeStrings
import vault.ui.settings.AboutStrings
import vault.ui.settings.HelpStrings
import vault.ui.settings.PrivacyStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// What the app promises about the internet must be true with the feature
// and without it. With the account too: AccountWordsTest.
class DriveWordsTest {
    private fun help(withDrive: Boolean, withAccount: Boolean = false) = HelpStrings.sections(withDrive, withAccount).flatMap { it.topics }

    private fun localOnly(withDrive: Boolean) = PrivacyStrings.localOnly(withDrive, withAccount = false)

    private fun does(withDrive: Boolean) = AboutStrings.does(withDrive, withAccount = false)

    private fun promises(withDrive: Boolean) = listOf(localOnly(withDrive), PrivacyStrings.shared(withDrive, withAccount = false), HomeStrings.noAccount) +
        does(withDrive) + help(withDrive).flatMap { listOf(it.question, it.answer) }

    private val driveTexts = promises(withDrive = true) +
        DriveProblem.entries.flatMap { problem -> DriveContents.entries.map { problemAdvice(problem, it).text } } +
        DriveConnection.entries.mapNotNull { connectAdvice(it).text } +
        listOf(
            DriveStrings.whatIsSaved, DriveStrings.onlyItsFiles, DriveStrings.nothingToUs, DriveStrings.googleAsks, DriveStrings.interrupted,
            DriveStrings.offer, DriveStrings.offerWhy, DriveStrings.otherFiles, DriveStrings.stopped, DriveStrings.placeInPhotos,
            DriveSettingsStrings.disconnectAgain, DriveSettingsStrings.googleNotTold, DriveSettingsStrings.lostPermissionBody,
            DriveSettingsStrings.staysThere, DriveSettingsStrings.eraseDisconnects, DriveSettingsStrings.howToSave,
            PrivacyStrings.driveBody, PrivacyStrings.eraseDrive, PrivacyStrings.googleNotTold,
        )

    @Test
    fun withoutTheFeatureTheAppStillSaysItUsesNoInternet() {
        assertTrue("não usa a internet" in localOnly(withDrive = false))
        promises(withDrive = false).forEach { assertFalse("Google Drive" in it, it) }
    }

    @Test
    fun withTheFeatureTheExceptionIsSaid() {
        val privacy = localOnly(withDrive = true)
        assertFalse("não usa a internet" in privacy)
        assertTrue("sem internet" in privacy && "Google Drive" in privacy && "não recebe" in privacy)
        assertTrue("ou salvar no seu Google Drive" in PrivacyStrings.shared(withDrive = true, withAccount = false))
        assertEquals(help(withDrive = false).size + 1, help(withDrive = true).size)
        assertEquals(help(withDrive = false, withAccount = true).size + 1, help(withDrive = true, withAccount = true).size)
        // What the app proves does not depend on the Drive.
        assertTrue(does(withDrive = true).containsAll(does(withDrive = false)))
    }

    // The account may give Habimetria a name and an e-mail, never a file.
    @Test
    fun onlyTheFilesAreSaidNotToReachHabimetria() {
        assertTrue("O Habimetria não recebe esses arquivos" in DriveStrings.nothingToUs)
        driveTexts.forEach { assertFalse("não recebe nada" in it, it) }
        assertFalse(Regex("e-mail[^.]*só neste celular").containsMatchIn(DriveStrings.nothingToUs))
        assertEquals("Conta do Google: ana@example.com", DriveSettingsStrings.account("ana@example.com"))
    }

    // The PDF may have arrived before the permission was lost.
    @Test
    fun noProblemClaimsThatNothingWasSent() {
        driveTexts.forEach { assertFalse("nada foi enviado" in it, it) }
    }

    @Test
    fun theNameIsWrittenInFullAndNothingIsCalledABackup() {
        driveTexts.forEach { text ->
            assertFalse(Regex("(?<!Google )Drive").containsMatchIn(text), text)
            assertFalse(Regex("backup|cópias? de segurança", RegexOption.IGNORE_CASE).containsMatchIn(text), text)
        }
    }
}
