package vault.ui.drive

import androidx.compose.runtime.Composable
import vault.drive.DriveContents
import vault.ui.components.ChipGroup
import vault.ui.components.ChoiceChip
import vault.ui.components.Notice
import vault.ui.components.NoticeKind
import vault.ui.components.SupportingText

// Asked every time, with the last answer selected. Without photos, or with
// the PDF already there, only one answer makes sense.
internal fun offeredContents(intent: DriveIntent, photos: Int): List<DriveContents> = when {
    intent == DriveIntent.ADD_PHOTOS -> listOf(DriveContents.PDF_AND_PHOTOS)
    photos == 0 -> listOf(DriveContents.PDF)
    else -> DriveContents.entries
}

internal fun selectedContents(offered: List<DriveContents>, tapped: DriveContents?, last: DriveContents): DriveContents =
    tapped?.takeIf { it in offered } ?: last.takeIf { it in offered } ?: offered.first()

@Composable
internal fun DriveChoice(
    offered: List<DriveContents>,
    selected: DriveContents,
    wifiOnly: Boolean,
    enabled: Boolean,
    onSelect: (DriveContents) -> Unit,
) {
    if (offered.size > 1) {
        ChipGroup {
            offered.forEach { ChoiceChip(contentsLabel(it), it == selected, { onSelect(it) }, enabled = enabled) }
        }
    }
    when (selected) {
        DriveContents.PDF -> SupportingText(DriveStrings.onlyPdfHelp)
        DriveContents.PDF_AND_PHOTOS -> {
            Notice(DriveStrings.placeInPhotos, NoticeKind.WARNING)
            if (!wifiOnly) SupportingText(DriveStrings.mobileData)
        }
    }
    SupportingText(if (wifiOnly) DriveStrings.leavesOnWifi else DriveStrings.leavesLater)
}

private fun contentsLabel(contents: DriveContents) = when (contents) {
    DriveContents.PDF -> DriveStrings.onlyPdf
    DriveContents.PDF_AND_PHOTOS -> DriveStrings.pdfAndPhotos
}
