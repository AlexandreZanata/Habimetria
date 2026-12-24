package vault.ui.concluded

import vault.local.db.LocalReport
import vault.local.formatDeviceTime
import vault.ui.verify.DetailLine
import vault.ui.verify.VerifyStrings
import vault.ui.verify.deviceCode

// Digests are shown whole so they can be copied and compared; the device
// code uses the same blocks as the screen that compares it.
internal fun reportDetailLines(stored: StoredReports, report: LocalReport?, offsetMinutes: Int): List<DetailLine> = listOfNotNull(
    report?.let { DetailLine(AdvancedStrings.detailVersion, it.versionNumber.toString()) },
    formatDeviceTime(report?.completedAtDevice, offsetMinutes)?.let { DetailLine(AdvancedStrings.detailGenerated, it) },
    report?.pdfSha256?.let { DetailLine(AdvancedStrings.detailPdf, it) },
    stored.dataSha256?.let { DetailLine(AdvancedStrings.detailData, it) },
    stored.signerKeyId?.let { DetailLine(VerifyStrings.deviceCode, deviceCode(it)) },
    stored.signerKeyId?.let {
        DetailLine(AdvancedStrings.detailKeyPlace, if (stored.keyInHardware) AdvancedStrings.keyInHardware else AdvancedStrings.keyInApp)
    },
    stored.dataFormat?.let { DetailLine(AdvancedStrings.detailFormat, "v$it") },
)
