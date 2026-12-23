package vault.ui.capture

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.activity.result.ActivityResultLauncher
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine

private val PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

// Foreground location only, asked by the first photo. Refusing it never
// blocks a capture: the photo is saved without a position.
class AndroidLocationAccess(private val context: Context) : LocationAccess {
    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private var waiting: CancellableContinuation<Unit>? = null

    fun attach(launcher: ActivityResultLauncher<Array<String>>) {
        this.launcher = launcher
    }

    fun detach(launcher: ActivityResultLauncher<Array<String>>) {
        if (this.launcher === launcher) this.launcher = null
    }

    fun onResult() {
        waiting?.let {
            waiting = null
            if (it.isActive) it.resume(Unit)
        }
    }

    override fun isGranted(): Boolean =
        PERMISSIONS.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override suspend fun request() {
        val prompt = launcher ?: return
        suspendCancellableCoroutine { continuation ->
            waiting?.cancel()
            waiting = continuation
            continuation.invokeOnCancellation { if (waiting === continuation) waiting = null }
            prompt.launch(PERMISSIONS)
        }
    }

    // The tracker reads the last known position; asking for a new one
    // when the camera opens makes it recent by the time the photo exists.
    @SuppressLint("MissingPermission")
    override fun warmUp() {
        if (!isGranted()) return
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            try {
                if (!manager.isProviderEnabled(provider)) continue
                if (Build.VERSION.SDK_INT >= 30) {
                    manager.getCurrentLocation(provider, null, context.mainExecutor) { }
                } else {
                    @Suppress("DEPRECATION")
                    manager.requestSingleUpdate(provider, { }, Looper.getMainLooper())
                }
            } catch (_: SecurityException) {
                // Precise location refused: the other provider still answers.
            } catch (_: IllegalArgumentException) {
                // Devices without this provider.
            }
        }
    }
}
