package vault.account

import android.app.PendingIntent
import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreateCredentialRequest
import androidx.credentials.CreateCredentialResponse
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.PrepareGetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialException
import java.util.concurrent.Executor

// Stands in for Android's Credential Manager. `answer` decides what Google
// does with a question: by default nothing comes back.
internal class FakeCredentials : CredentialManager {
    val requests = mutableListOf<GetCredentialRequest>()
    val contexts = mutableListOf<Context>()
    var cleared = 0
        private set
    var answer: (CredentialManagerCallback<GetCredentialResponse, GetCredentialException>) -> Unit = { }
    var clearing: (CredentialManagerCallback<Void?, ClearCredentialException>) -> Unit = { it.onResult(null) }

    fun accept() {
        answer = { it.onResult(GetCredentialResponse(CREDENTIAL)) }
    }

    override fun getCredentialAsync(
        context: Context, request: GetCredentialRequest, cancellationSignal: CancellationSignal?, executor: Executor,
        callback: CredentialManagerCallback<GetCredentialResponse, GetCredentialException>,
    ) {
        requests += request
        contexts += context
        answer(callback)
    }

    override fun clearCredentialStateAsync(
        request: ClearCredentialStateRequest, cancellationSignal: CancellationSignal?, executor: Executor,
        callback: CredentialManagerCallback<Void?, ClearCredentialException>,
    ) {
        cleared++
        clearing(callback)
    }

    override fun getCredentialAsync(
        context: Context, pendingGetCredentialHandle: PrepareGetCredentialResponse.PendingGetCredentialHandle,
        cancellationSignal: CancellationSignal?, executor: Executor,
        callback: CredentialManagerCallback<GetCredentialResponse, GetCredentialException>,
    ) = error("not used")

    override fun prepareGetCredentialAsync(
        request: GetCredentialRequest, cancellationSignal: CancellationSignal?, executor: Executor,
        callback: CredentialManagerCallback<PrepareGetCredentialResponse, GetCredentialException>,
    ) = error("not used")

    override fun createCredentialAsync(
        context: Context, request: CreateCredentialRequest, cancellationSignal: CancellationSignal?, executor: Executor,
        callback: CredentialManagerCallback<CreateCredentialResponse, CreateCredentialException>,
    ) = error("not used")

    override fun createSettingsPendingIntent(): PendingIntent = error("not used")

    companion object {
        val CREDENTIAL: Credential = CustomCredential("test", Bundle())
    }
}
