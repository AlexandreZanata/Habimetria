package vault.ui.drive

import vault.drive.DriveContents
import vault.drive.DriveCopy
import vault.local.formatDeviceTime
import vault.ui.Strings
import vault.ui.concluded.AdvancedStrings

internal enum class DriveMood { OFFER, WAITING, SENDING, SAVED, STOPPED }

// What the panel says about one Report. `status` is announced when it
// changes; `count` is not, or a screen reader would read every file.
internal data class DrivePanelState(
    val mood: DriveMood,
    val status: String,
    val detail: String? = null,
    val count: String? = null,
    val progress: Float? = null,
    val action: DriveAction? = null,
    val offersPhotos: Boolean = false,
    // Gives up what was not sent, so a problem never stays on the page for
    // good. The panel then says what is really there.
    val offersCancel: Boolean = false,
)

// `otherFiles`: something of this Inspection is in the Drive, which says
// nothing about the Report on screen. `photos` counts the originals.
internal fun drivePanelState(copy: DriveCopy, otherFiles: Boolean, photos: Int, offsetMinutes: Int): DrivePanelState = when (copy) {
    DriveCopy.None -> DrivePanelState(
        DriveMood.OFFER, DriveStrings.offer,
        detail = if (otherFiles) DriveStrings.otherFiles else DriveStrings.offerWhy, action = DriveAction.SAVE,
    )
    is DriveCopy.Waiting -> DrivePanelState(DriveMood.WAITING, DriveStrings.waiting(copy.wifiOnly), action = DriveAction.CANCEL)
    is DriveCopy.Sending -> DrivePanelState(
        DriveMood.SENDING, DriveStrings.sending,
        count = DriveStrings.sendingFile(copy.sent, copy.total),
        progress = if (copy.sent > 0 && copy.total > 0) copy.sent / copy.total.toFloat() else null,
        action = DriveAction.CANCEL,
    )
    is DriveCopy.Saved -> DrivePanelState(
        DriveMood.SAVED, DriveStrings.saved(formatDeviceTime(copy.savedAt, offsetMinutes)),
        detail = if (copy.contents == DriveContents.PDF) DriveStrings.savedPdf else DriveStrings.savedAll,
        action = if (copy.link == null) null else DriveAction.OPEN,
        offersPhotos = copy.contents == DriveContents.PDF && photos > 0,
    )
    is DriveCopy.Stopped -> problemAdvice(copy.problem, copy.contents).let {
        DrivePanelState(DriveMood.STOPPED, DriveStrings.stopped, detail = it.text, action = it.action, offersCancel = true)
    }
}

internal fun driveActionLabel(action: DriveAction): String = when (action) {
    DriveAction.SAVE -> DriveStrings.save
    DriveAction.CANCEL -> DriveStrings.cancelSending
    DriveAction.OPEN -> DriveStrings.open
    DriveAction.RETRY -> Strings.tryAgain
    DriveAction.RECONNECT -> DriveStrings.reconnect
    DriveAction.SAVE_PDF_ONLY -> DriveStrings.savePdfOnly
    DriveAction.VERIFY -> AdvancedStrings.verify
}
