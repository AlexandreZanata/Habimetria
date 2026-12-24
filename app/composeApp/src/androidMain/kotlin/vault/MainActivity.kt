package vault

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import vault.nav.VaultNavigator
import vault.ui.App
import vault.ui.shell.SystemBars

// The window only. Everything with state lives in HabimetriaApp; this
// class lends it the launchers that need an Activity.
class MainActivity : ComponentActivity() {
    private val app get() = application as HabimetriaApp

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { app.camera.onResult(it) }
    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { app.files.onResult(it) }
    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        app.location.onResult()
    }
    private val askGoogle = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        app.driveScreen.onResult(it)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        val container = app.container
        container.startup.start(keepWizard = savedInstanceState != null)
        if (savedInstanceState == null) app.resumeDrive()
        wireSystemBack(container.navigator)
        setContent { App(container, ::applySystemBars) }
    }

    // Not in onCreate: when a second window of the app closes, the one below
    // comes back without being created again. Before any answer is delivered.
    override fun onStart() {
        super.onStart()
        app.camera.attach(takePicture)
        app.files.attach(openDocument)
        app.location.attach(askLocation)
        app.driveScreen.attach(askGoogle)
        app.accountScreen.attach(this)
    }

    override fun onDestroy() {
        app.camera.detach(takePicture)
        app.files.detach(openDocument)
        app.location.detach(askLocation)
        app.driveScreen.detach(askGoogle, closing = isFinishing)
        app.accountScreen.detach(this, closing = isFinishing)
        super.onDestroy()
    }

    // The system gesture and the arrow in the header share one rule. On a
    // root with nothing to go back to, Android closes the app itself.
    private fun wireSystemBack(navigator: VaultNavigator) {
        val callback = object : OnBackPressedCallback(navigator.canGoBack.value) {
            override fun handleOnBackPressed() {
                navigator.back()
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) { navigator.canGoBack.collect { callback.isEnabled = it } }
        }
    }

    private fun applySystemBars(bars: SystemBars) {
        WindowCompat.getInsetsController(window, window.decorView).run {
            isAppearanceLightStatusBars = !bars.lightStatusIcons
            isAppearanceLightNavigationBars = !bars.lightNavigationIcons
        }
    }
}
