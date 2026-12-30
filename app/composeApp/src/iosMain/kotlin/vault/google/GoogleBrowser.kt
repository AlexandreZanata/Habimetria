package vault.google

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorCodeCanceledLogin
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorDomain
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// The system owns the page and returns the redirect only to this session.
// Each interaction is independent, including a Drive account different from
// the one chosen to enter Habimetria.
internal class GoogleBrowser : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): UIWindow? =
        UIApplication.sharedApplication.connectedScenes.filterIsInstance<UIWindowScene>()
            .flatMap { it.windows }.filterIsInstance<UIWindow>().firstOrNull { it.isKeyWindow() }

    suspend fun open(address: String, scheme: String): String? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val url = requireNotNull(NSURL.URLWithString(address))
            val browser = ASWebAuthenticationSession(url, scheme) { result, error ->
                if (continuation.isActive) {
                    val answer = result?.absoluteString
                    when {
                        error?.domain == ASWebAuthenticationSessionErrorDomain &&
                            error?.code == ASWebAuthenticationSessionErrorCodeCanceledLogin -> continuation.resume(null)
                        error == null && answer != null -> continuation.resume(answer)
                        else -> continuation.resumeWithException(IllegalStateException("No Google response"))
                    }
                }
            }
            browser.presentationContextProvider = this@GoogleBrowser
            browser.prefersEphemeralWebBrowserSession = true
            if (browser.start()) {
                continuation.invokeOnCancellation { dispatch_async(dispatch_get_main_queue()) { browser.cancel() } }
            } else {
                continuation.resumeWithException(IllegalStateException("Google sign-in unavailable"))
            }
        }
    }
}
