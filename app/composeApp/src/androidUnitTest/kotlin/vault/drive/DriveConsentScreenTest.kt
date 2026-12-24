package vault.drive

import android.app.Activity
import android.content.IntentSender
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityOptionsCompat
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class DriveConsentScreenTest {
    private val screen = DriveConsentScreen()
    private val first = FakeLauncher()
    private val second = FakeLauncher()
    private val answer = ActivityResult(Activity.RESULT_OK, null)

    @BeforeTest fun mainThread() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun releaseMainThread() = Dispatchers.resetMain()

    @Test fun theAnswerSurvivesARotation() = runTest {
        screen.attach(first)
        val asking = async { screen.open(question()) }
        runCurrent()
        assertEquals(1, first.opened)
        screen.detach(first, closing = false)
        screen.attach(second)
        screen.onResult(answer)
        assertSame(answer, asking.await())
        assertEquals(0, second.opened)
    }

    @Test fun closingTheActivityAnswersWhoWaits() = runTest {
        screen.attach(first)
        val asking = async { screen.open(question()) }
        runCurrent()
        screen.detach(first, closing = false)
        screen.attach(second)
        screen.detach(second, closing = true)
        assertNull(asking.await())
    }

    // Android may end an Activity seconds after the next one is in use.
    @Test fun anActivityThatEndsLateDoesNotAnswerForTheNext() = runTest {
        screen.attach(first)
        screen.attach(second)
        val asking = async { screen.open(question()) }
        runCurrent()
        screen.detach(first, closing = true)
        runCurrent()
        assertFalse(asking.isCompleted)
        screen.onResult(answer)
        assertSame(answer, asking.await())
    }

    @Test fun withoutAnActivityNothingOpens() = runTest {
        assertNull(screen.open(question()))
        screen.attach(FakeLauncher { throw IllegalStateException("closing") })
        assertNull(screen.open(question()))
        screen.onResult(answer)
    }
}

private fun question(): IntentSender =
    IntentSender::class.java.getDeclaredConstructor().apply { isAccessible = true }.newInstance()

private class FakeLauncher(private val open: () -> Unit = {}) : ActivityResultLauncher<IntentSenderRequest>() {
    var opened = 0
        private set
    override val contract: ActivityResultContract<IntentSenderRequest, *> = ActivityResultContracts.StartIntentSenderForResult()

    override fun launch(input: IntentSenderRequest, options: ActivityOptionsCompat?) {
        open()
        opened++
    }

    override fun unregister() = Unit
}
