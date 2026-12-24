package vault.ui.concluded

import vault.local.EXTERNAL_METHOD_TIMESTAMP

// Names of the other files made from a Report, built on the name of its
// PDF, so everything about one Inspection sorts together and reads well.
internal fun responsibilityFileName(type: String, pdfName: String): String =
    "${responsibilityLabel(type).replace('/', '-')} - $pdfName"

internal fun signedFileName(method: String, pdfName: String): String {
    val mark = if (method == EXTERNAL_METHOD_TIMESTAMP) "carimbo" else "assinado"
    return "${pdfName.removeSuffix(".pdf")} - $mark.pdf"
}
