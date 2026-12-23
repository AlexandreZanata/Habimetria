package vault.documents

// Hands a finished file to other apps. `fileName` is what people see
// there; the stored file keeps its ID and never changes.
interface PlatformDocuments {
    fun share(path: String, mime: String, fileName: String)

    // False when no installed app can show this kind of file.
    fun open(path: String, mime: String, fileName: String): Boolean
}

const val PDF_MIME = "application/pdf"
const val ZIP_MIME = "application/zip"
