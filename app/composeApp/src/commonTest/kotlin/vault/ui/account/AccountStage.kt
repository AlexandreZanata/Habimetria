package vault.ui.account

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

// The state of the account with a service, a Google and a process to run in.
internal class AccountStage(private val test: TestScope, val service: FakeAccountService = FakeAccountService()) {
    val google = FakeGoogleEntry()
    val pages = AccountPages(SERVICE)
    private val process = CoroutineScope(StandardTestDispatcher(test.testScheduler) + Job())
    val state = AccountState(service.sessions, google, pages, process)

    // Everything that was asked ends.
    suspend fun settle() = process.coroutineContext.job.children.toList().forEach { it.join() }

    // What was asked starts, and may stay waiting for somebody.
    fun turn() = test.testScheduler.runCurrent()

    suspend fun open(visit: String = "first") {
        state.open(visit)
        settle()
    }

    suspend fun enter() {
        state.enter()
        google.accept()
        settle()
    }

    fun text(visit: String = "first") = state.newsFor(visit)?.text
}

internal fun accountTest(service: FakeAccountService = FakeAccountService(), test: suspend AccountStage.() -> Unit) =
    runTest { AccountStage(this, service).test() }

// Somebody entered in an earlier start of the app.
internal fun insideTest(test: suspend AccountStage.() -> Unit) =
    accountTest(FakeAccountService().apply { vault.record = saved() }, test)
