package vault.account

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

// Credential Manager opens Google's screen over an Activity and may still need
// one after the phone was rotated. One instance serves the whole process and
// always points to the Activity in use, never to one that ended. Used on the
// main thread only.
class GoogleSignInScreen(private val wrap: (Context) -> MutableContextWrapper = ::MutableContextWrapper) {
    private var activity: Activity? = null
    private var shown: MutableContextWrapper? = null
    private var waiting: Deferred<*>? = null

    fun attach(activity: Activity) {
        this.activity = activity
        shown?.baseContext = activity
    }

    // `closing`: the Activity ends for good and takes Google's screen with it,
    // so whoever waits is answered now instead of waiting forever. An Activity
    // that ends late says nothing about the one that replaced it.
    fun detach(activity: Activity, closing: Boolean) {
        if (this.activity !== activity) return
        this.activity = null
        shown?.baseContext = activity.applicationContext
        if (closing) waiting?.cancel()
    }

    // Null when there is no Activity, or when it closed for good before the
    // answer. One question at a time: AccountState asks nothing twice.
    suspend fun <T : Any> over(ask: suspend (Context) -> T): T? = withContext(Dispatchers.Main.immediate) {
        val context = wrap(activity ?: return@withContext null)
        try {
            coroutineScope {
                val asking = async { ask(context) }
                shown = context
                waiting = asking
                asking.await()
            }
        } catch (_: CancellationException) {
            // Whoever asked may have given up itself.
            currentCoroutineContext().ensureActive()
            null
        } finally {
            shown = null
            waiting = null
        }
    }
}
