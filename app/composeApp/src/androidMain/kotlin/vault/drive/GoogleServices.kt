package vault.drive

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

// Phones without Google services never see the feature. Services that are
// old or being updated still count: the phone has them and the queue waits.
fun hasGoogleServices(context: Context): Boolean =
    when (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)) {
        ConnectionResult.SUCCESS,
        ConnectionResult.SERVICE_UPDATING,
        ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> true
        else -> false
    }
