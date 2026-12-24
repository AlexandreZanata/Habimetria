package vault

import android.app.Application
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import io.ktor.client.engine.android.Android
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okio.IOException
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.AndroidGoogleEntry
import vault.account.AndroidSessionVault
import vault.account.GoogleChoice
import vault.account.GoogleSignInScreen
import vault.account.androidDeviceIdentity
import vault.account.phoneLabel
import vault.api.AppContext
import vault.api.appFilesDir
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
import vault.ui.account.AccountTraces
import vault.ui.account.OptionalAccount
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
    val accountScreen = GoogleSignInScreen()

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

    private val accountVault by lazy { AndroidSessionVault(this) }
    private val deviceIdentity by lazy { androidDeviceIdentity(this) }

    // Null in builds without the account. The phone's own HTTPS engine follows
    // its certificates and network rules, as for the Drive.
    private fun optionalAccount(scope: CoroutineScope): OptionalAccount? {
        val origin = getString(R.string.account_origin).ifEmpty { return null }
        val label = phoneLabel(Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty())
        return OptionalAccount(
            sessions = AccountSessions(
                AccountApi(origin, Android), accountVault, deviceIdentity::id, "android", label,
                // Counts while the phone sleeps, as System.nanoTime() does not.
                clock = SystemClock::elapsedRealtime,
            ),
            google = AndroidGoogleEntry(this, accountScreen, getString(R.string.google_server_client_id)),
            origin = origin,
            hasGoogleServices = hasGoogleServices(this),
            scope = scope,
        )
    }

    val container: AppContainer by lazy {
        val scope = MainScope()
        AppContainer(
            session = session,
            scope = scope,
            camera = camera,
            location = location,
            files = files,
            documents = AndroidDocuments(this),
            renderer = AndroidPlanRenderer(),
            versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
            privacyPolicyUrl = getString(R.string.privacy_policy_url).ifEmpty { null },
            account = optionalAccount(scope),
            // Also without the account: an earlier version may have had it.
            accountTraces = AccountTraces(accountVault, deviceIdentity::erase, GoogleChoice(this)::forget),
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
