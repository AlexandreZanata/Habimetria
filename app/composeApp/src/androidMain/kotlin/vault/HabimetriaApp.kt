package vault

import android.app.Application
import android.os.StatFs
import io.ktor.client.engine.android.Android
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okio.IOException
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.AndroidSessionVault
import vault.api.AppContext
import vault.api.appFilesDir
import vault.api.platformEngine
import vault.app.R
import vault.documents.AndroidDocuments
import vault.drive.AndroidDriveAccess
import vault.drive.AndroidDriveSchedule
import vault.drive.DriveConsentScreen
import vault.drive.DriveExport
import vault.drive.GoogleDriveExport
import vault.drive.hasGoogleServices
import vault.drive.logDriveProblem
import vault.local.FreeSpace
import vault.local.openLocalSession
import vault.pdf.AndroidPlanRenderer
import vault.ui.AppContainer
import vault.ui.capture.AndroidLocationAccess
import vault.ui.capture.AndroidPhotoCapture
import vault.ui.files.AndroidFilePicker

// Owns what must survive the Activity: rotating the phone, or Android
// recreating the screen while the camera is open, finds the same photo in
// progress, the same PDF being written and the same place in the app.
class HabimetriaApp : Application() {
    val camera = AndroidPhotoCapture()
    val files = AndroidFilePicker()
    val location by lazy { AndroidLocationAccess(this) }
    val driveScreen = DriveConsentScreen()

    private val session by lazy {
        openLocalSession(appFilesDir(), freeSpace = FreeSpace { StatFs(filesDir.path).availableBytes })
    }

    private val googleDrive: GoogleDriveExport? by lazy {
        if (!resources.getBoolean(R.bool.google_drive) || !hasGoogleServices(this)) return@lazy null
        GoogleDriveExport(session, AndroidDriveAccess(this, driveScreen, Android), AndroidDriveSchedule(this), Android)
    }

    // The upload job opens this without `container`: with the app closed
    // there is no interface to prepare. Null in builds without the feature
    // and on phones without Google services.
    val drive: DriveExport? get() = googleDrive

    val container: AppContainer by lazy {
        AppContainer(
            session = session,
            scope = MainScope(),
            camera = camera,
            location = location,
            files = files,
            documents = AndroidDocuments(this),
            renderer = AndroidPlanRenderer(),
            versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
            privacyPolicyUrl = getString(R.string.privacy_policy_url).ifEmpty { null },
            accountFactory = { origin ->
                AccountSessions(
                    AccountApi(origin, platformEngine()), AndroidSessionVault(this),
                    { UUID.randomUUID().toString() }, "android", "Android",
                )
            },
            drive = drive,
        )
    }

    // A force stop erases the jobs of the app while the queue stays on the
    // phone, and after failures the next try may be hours away. Opening the
    // app asks again when something waits and nothing is being sent.
    fun resumeDrive() {
        val export = googleDrive ?: return
        container.scope.launch(Dispatchers.Default) {
            try {
                export.requestWaiting()
            } catch (e: IOException) {
                logDriveProblem("queue not resumed: ${e.javaClass.simpleName}")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        AppContext.app = this
    }
}
