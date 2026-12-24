package vault.drive

import android.app.PendingIntent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import java.lang.reflect.Proxy

// Google's client without Google. The interface names internal types of the
// library, so a proxy stands in for it.
internal class FakeAuthorization {
    var authorized: () -> Task<AuthorizationResult> = { Tasks.forResult(allowed("token")) }
    // For a request that names an account; null answers like the others.
    var named: (() -> Task<AuthorizationResult>)? = null
    var revoked: () -> Task<Void> = { Tasks.forResult(null) }
    val calls = mutableListOf<String>()

    val client = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AuthorizationClient::class.java)) { _, method, arguments ->
        calls += method.name
        when (method.name) {
            "authorize" -> if ((arguments[0] as AuthorizationRequest).account == null) authorized() else (named ?: authorized)()
            "revokeAccess" -> revoked()
            "clearToken" -> Tasks.forResult<Void>(null)
            else -> error("unexpected ${method.name}")
        }
    } as AuthorizationClient
}

internal fun allowed(token: String?, scopes: List<String> = listOf(DRIVE_FILE_SCOPE)) =
    AuthorizationResult(null, token, null, scopes, null, null)

// What Google answers when it needs its own screen.
internal fun needsScreen(): AuthorizationResult {
    val screen = PendingIntent::class.java.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
    return AuthorizationResult(null, null, null, emptyList(), null, screen)
}

internal fun refusal(code: Int) = ApiException(Status(code))

// The way a connection to Google's services that failed is told.
internal fun failedConnection(reason: Int) = ApiException(Status(ConnectionResult(reason), "not connected"))
