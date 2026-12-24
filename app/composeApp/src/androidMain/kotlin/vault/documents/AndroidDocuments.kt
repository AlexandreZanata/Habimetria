package vault.documents

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import vault.ui.Strings
import vault.ui.files.sharedFileUri

// Other apps get read access to exactly one file, only while they use it.
class AndroidDocuments(private val context: Context) : PlatformDocuments {
    override fun share(path: String, mime: String, fileName: String) {
        val uri = uriOf(path, fileName)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            putExtra(Intent.EXTRA_SUBJECT, fileName.substringBeforeLast('.'))
            grantRead(uri)
        }
        context.startActivity(Intent.createChooser(send, Strings.shareTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun open(path: String, mime: String, fileName: String): Boolean {
        val uri = uriOf(path, fileName)
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            grantRead(uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(view)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun uriOf(path: String, fileName: String): Uri = context.sharedFileUri(File(path), fileName)

    private fun Intent.grantRead(uri: Uri) {
        clipData = android.content.ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
