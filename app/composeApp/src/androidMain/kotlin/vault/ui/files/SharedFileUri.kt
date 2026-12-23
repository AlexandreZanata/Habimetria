package vault.ui.files

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

// The provider is declared once in the manifest under the application ID
// and only reaches the folders listed in res/xml/filepaths.xml.
fun Context.sharedFileUri(file: File, displayName: String = file.name): Uri =
    FileProvider.getUriForFile(this, "$packageName.fileprovider", file, displayName)
