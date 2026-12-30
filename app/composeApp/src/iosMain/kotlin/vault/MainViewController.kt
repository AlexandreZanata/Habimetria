package vault

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.MainScope
import platform.Foundation.NSBundle
import vault.api.appFilesDir
import vault.api.iosFreeSpace
import vault.api.prepareIosLocalStore
import vault.documents.PlatformDocuments
import vault.drive.IosDriveJobs
import vault.drive.IosDriveScheduler
import vault.google.IosGoogle
import vault.local.openLocalSession
import vault.pdf.IosPlanRenderer
import vault.ui.App
import vault.ui.AppContainer
import vault.ui.capture.IosCamera
import vault.ui.capture.IosLocationAccess
import vault.ui.capture.IosPhotoCapture
import vault.ui.files.IosFilePicker
import vault.ui.files.IosFileSource

interface IosChrome {
    fun appearance(mode: String)
    fun status(lightIcons: Boolean)
}

// One process, including a cold launch by BGTaskScheduler. The UI (and
// navigation recovery) starts only on the first connection of a scene.
class IosAppHost @Throws(Exception::class) constructor(
    documents: PlatformDocuments,
    camera: IosCamera,
    files: IosFileSource,
    scheduler: IosDriveScheduler,
) {
    init { check(prepareIosLocalStore()) { "private storage unavailable" } }

    private val scope = MainScope()
    private val session = openLocalSession(appFilesDir(), freeSpace = iosFreeSpace())
    private val jobs = IosDriveJobs(scheduler)
    private val google = IosGoogle(session, scope)
    private val drive = jobs.bind(google.drive(jobs))
    private val container by lazy {
        AppContainer(
            session = session, scope = scope,
            camera = IosPhotoCapture(camera),
            location = IosLocationAccess(),
            files = IosFilePicker(files),
            documents = documents,
            renderer = IosPlanRenderer(),
            versionName = info("CFBundleShortVersionString").orEmpty(),
            privacyPolicyUrl = info("HabimetriaPrivacyPolicyURL")?.takeIf { it.startsWith("https://") },
            account = google.account,
            accountTraces = google.accountTraces,
            drive = drive,
        )
    }

    private fun info(key: String) = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String

    @OptIn(ExperimentalComposeUiApi::class)
    @Throws(Exception::class)
    fun controller(chrome: IosChrome): platform.UIKit.UIViewController {
        val app = container
        app.startup.start()
        chrome.appearance(app.theme.mode.value.code)
        return ComposeUIViewController {
            val mode by app.theme.mode.collectAsState()
            LaunchedEffect(mode) { chrome.appearance(mode.code) }
            val canGoBack by app.navigator.canGoBack.collectAsState()
            BackHandler(enabled = canGoBack) { app.navigator.back() }
            App(app) { chrome.status(it.lightStatusIcons) }
        }
    }
}
