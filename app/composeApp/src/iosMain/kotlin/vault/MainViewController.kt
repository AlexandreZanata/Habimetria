package vault

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.MainScope
import platform.Foundation.NSBundle
import platform.Foundation.NSUUID
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.IosSessionVault
import vault.api.appFilesDir
import vault.api.platformEngine
import vault.documents.PlatformDocuments
import vault.local.openLocalSession
import vault.pdf.IosPlanRenderer
import vault.ui.App
import vault.ui.AppContainer
import vault.ui.capture.IosPhotoCapture
import vault.ui.capture.NoLocationAccess
import vault.ui.files.IosFilePicker

private var shared: AppContainer? = null

// Entry point embedded by iosApp's ContentView. The Swift host opens and
// shares documents; one container serves the whole process, as on Android.
fun MainViewController(documents: PlatformDocuments) = ComposeUIViewController {
    val container = shared ?: createContainer(documents).also {
        shared = it
        it.startup.start()
    }
    App(container)
}

// Core Location asks for its own permission on the first photo.
private fun createContainer(documents: PlatformDocuments) = AppContainer(
    session = openLocalSession(appFilesDir()),
    scope = MainScope(),
    camera = IosPhotoCapture(),
    location = NoLocationAccess,
    files = IosFilePicker(),
    documents = documents,
    renderer = IosPlanRenderer(),
    versionName = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
    accountFactory = { origin ->
        AccountSessions(
            AccountApi(origin, platformEngine()), IosSessionVault(appFilesDir()),
            { NSUUID().UUIDString.lowercase() }, "ios", "iPhone",
        )
    },
)
