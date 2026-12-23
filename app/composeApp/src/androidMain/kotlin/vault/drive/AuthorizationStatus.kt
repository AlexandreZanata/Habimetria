package vault.drive

import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

private const val LOG_TAG = "HabimetriaDrive"

private val UNKNOWN_BUILD = setOf(
    ConnectionResult.DEVELOPER_ERROR,
    ConnectionResult.API_DISABLED,
    ConnectionResult.API_DISABLED_FOR_CONNECTION,
)

// Google's status codes in the words of the app. A build Google does not
// know answers DEVELOPER_ERROR, alone or as the reason of a connection that
// failed. A code nobody foresaw counts as passing: trying again is harmless.
internal fun ApiException.toGrant(): DriveGrant {
    val reason = status.connectionResult?.errorCode
    logDriveProblem("authorization status $statusCode, connection ${reason ?: "ok"}")
    return when {
        statusCode == CommonStatusCodes.DEVELOPER_ERROR || reason in UNKNOWN_BUILD -> DriveGrant.NotEnabled
        statusCode == CommonStatusCodes.CANCELED -> DriveGrant.Refused
        statusCode == CommonStatusCodes.SIGN_IN_REQUIRED ||
            statusCode == CommonStatusCodes.INVALID_ACCOUNT ||
            statusCode == CommonStatusCodes.RESOLUTION_REQUIRED -> DriveGrant.NeedsUser
        else -> DriveGrant.Unreachable
    }
}

// Codes and class names only: a message from Google may carry the account.
internal fun logDriveProblem(what: String) {
    Log.w(LOG_TAG, what)
}
