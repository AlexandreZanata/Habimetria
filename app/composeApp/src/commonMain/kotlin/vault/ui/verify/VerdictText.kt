package vault.ui.verify

import vault.local.FileStatus
import vault.ui.components.NoticeKind

// The answer in plain words. `problems` names everything that failed, so
// one altered photo never hides an altered PDF.
data class VerdictText(val kind: NoticeKind, val title: String, val body: String, val problems: List<String>)

internal fun verdictText(check: ReportCheck, local: Boolean): VerdictText = when {
    !check.readable -> VerdictText(
        NoticeKind.ERROR, VerifyStrings.unreadableTitle,
        if (local) VerifyStrings.changedLocal else VerifyStrings.unreadableReceived, emptyList(),
    )
    check.intact -> VerdictText(
        NoticeKind.SUCCESS, VerifyStrings.intactTitle,
        if (local) VerifyStrings.intactLocal else VerifyStrings.intactReceived, emptyList(),
    )
    else -> VerdictText(
        NoticeKind.ERROR, VerifyStrings.changedTitle,
        if (local) VerifyStrings.changedLocal else VerifyStrings.changedReceived, problemsOf(check),
    )
}

private fun problemsOf(check: ReportCheck): List<String> = buildList {
    when (check.pdf) {
        FileStatus.OK -> Unit
        FileStatus.MISSING -> add(VerifyStrings.pdfMissing)
        FileStatus.MODIFIED -> add(VerifyStrings.pdfChanged)
    }
    when (check.data) {
        FileStatus.OK -> Unit
        FileStatus.MISSING -> add(VerifyStrings.dataMissing)
        FileStatus.MODIFIED -> add(VerifyStrings.dataChanged)
    }
    val photos = check.photos
    if (photos.missing > 0) add(VerifyStrings.photosMissing(photos.missing))
    if (photos.changed > 0) add(VerifyStrings.photosChanged(photos.changed))
    if (!photos.intact && photos.missing == 0 && photos.changed == 0) add(VerifyStrings.photosChangedHere)
    if (!check.signatureValid || check.receipt != FileStatus.OK) add(VerifyStrings.signatureFails)
    if (!check.declarationsIntact) add(VerifyStrings.declarationsFail)
}
