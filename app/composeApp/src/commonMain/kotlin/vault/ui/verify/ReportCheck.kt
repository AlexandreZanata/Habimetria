package vault.ui.verify

import vault.local.DeclarationCheck
import vault.local.FileStatus
import vault.local.PackageVerdict
import vault.local.ReportVerification

// `missing` and `changed` count photos and the attached ART/RRT. The check
// of the local Report only says whether all of them are intact.
data class PhotoCheck(val total: Int, val missing: Int = 0, val changed: Int = 0, val intact: Boolean = true)

// What one verification found, in the same shape for a received ZIP and
// for the Report stored here. Who issued it is a separate question: trust
// comes from the user's own list, never from the files.
data class ReportCheck(
    val readable: Boolean,
    val pdf: FileStatus,
    val data: FileStatus,
    val receipt: FileStatus,
    val photos: PhotoCheck,
    val signatureValid: Boolean,
    val declarationsIntact: Boolean,
    val declarations: List<DeclarationCheck>,
    val signerKeyId: String?,
) {
    val intact: Boolean
        get() = readable && pdf == FileStatus.OK && data == FileStatus.OK && receipt == FileStatus.OK &&
            photos.intact && signatureValid && declarationsIntact
}

// The verifier gives up on files it cannot read and then checks no photo;
// a real Inspection always has some.
internal fun packageCheck(verdict: PackageVerdict) = ReportCheck(
    readable = verdict.evidencesChecked > 0 || verdict.manifest == FileStatus.MISSING,
    pdf = verdict.pdf,
    data = verdict.manifest,
    receipt = verdict.receipt,
    photos = PhotoCheck(
        total = verdict.evidencesChecked,
        missing = verdict.evidencesMissing.size,
        changed = verdict.evidencesModified.size,
        intact = verdict.evidencesMissing.isEmpty() && verdict.evidencesModified.isEmpty(),
    ),
    signatureValid = verdict.signatureValid,
    declarationsIntact = verdict.declarationsIntact,
    declarations = verdict.declarations,
    signerKeyId = verdict.signerKeyId,
)

internal fun localCheck(
    verification: ReportVerification,
    pdfExists: Boolean,
    photos: Int,
    signerKeyId: String,
    declarations: List<DeclarationCheck>,
) = ReportCheck(
    readable = true,
    pdf = if (pdfExists) statusOf(verification.pdfIntact) else FileStatus.MISSING,
    data = statusOf(verification.manifestOk),
    receipt = statusOf(verification.receiptOk),
    photos = PhotoCheck(photos, intact = verification.originalsIntact),
    signatureValid = verification.manifestOk && verification.receiptOk,
    declarationsIntact = verification.declarationsIntact,
    declarations = declarations,
    signerKeyId = signerKeyId,
)

private fun statusOf(intact: Boolean) = if (intact) FileStatus.OK else FileStatus.MODIFIED
