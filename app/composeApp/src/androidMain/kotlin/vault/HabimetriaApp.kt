package vault

import android.app.Application
import android.os.StatFs
import java.util.UUID
import kotlinx.coroutines.MainScope
import vault.account.AccountApi
import vault.account.AccountSessions
import vault.account.AndroidSessionVault
import vault.api.AppContext
import vault.api.appFilesDir
import vault.api.platformEngine
import vault.app.R
import vault.documents.AndroidDocuments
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

    val container: AppContainer by lazy {
        AppContainer(
            session = openLocalSession(appFilesDir(), freeSpace = FreeSpace { StatFs(filesDir.path).availableBytes }),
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
        )
    }

    override fun onCreate() {
        super.onCreate()
        AppContext.app = this
    }
}
