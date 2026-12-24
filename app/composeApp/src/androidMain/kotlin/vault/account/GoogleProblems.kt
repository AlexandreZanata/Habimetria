package vault.account

import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException

private const val LOG_TAG = "HabimetriaAccount"

// Credential Manager's failures in the words of the app. The provider is
// Google Play Services: a configuration failure means that it is off, or too
// old for this request. What nobody foresaw counts as unavailable.
internal fun GetCredentialException.toAnswer(): GoogleAnswer = when (this) {
    is GetCredentialCancellationException -> GoogleAnswer.Closed
    is NoCredentialException -> GoogleAnswer.NoAccount
    is GetCredentialProviderConfigurationException -> GoogleAnswer.OutdatedServices
    is GetCredentialInterruptedException -> GoogleAnswer.Interrupted
    else -> GoogleAnswer.Unavailable
}

// Names of answers and classes only: a message from Google may carry the
// account. The store build shortens class names; its mapping.txt has them.
internal fun logAccountProblem(what: String) {
    Log.w(LOG_TAG, what)
}
