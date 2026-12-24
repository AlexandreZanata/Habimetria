package vault.account

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GoogleSignInScreenTest {
    private val wrapper = RecordingWrapper()
    private val screen = GoogleSignInScreen { wrapper.apply { baseContext = it } }
    private val first = Activity()
    private val second = Activity()
    private val answer = CompletableDeferred<String>()

    @BeforeTest fun mainThread() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest fun releaseMainThread() = Dispatchers.resetMain()

    @Test fun theQuestionFollowsTheActivityInUse() = runTest {
        screen.attach(first)
        val asking = async { screen.over { answer.await() } }
        runCurrent()
        assertSame<Context?>(first, wrapper.base)
        screen.detach(first, closing = false)
        assertFalse(wrapper.base === first, "an Activity that ended is not kept")
        screen.attach(second)
        assertSame<Context?>(second, wrapper.base)
        answer.complete("identity")
        assertEquals("identity", asking.await())
    }

    @Test fun closingTheActivityAnswersWhoWaits() = runTest {
        screen.attach(first)
        val asking = async { screen.over { answer.await() } }
        runCurrent()
        screen.detach(first, closing = true)
        assertNull(asking.await())
        assertNull(screen.over { "nobody to show it" })
    }

    // Android may end an Activity seconds after the next one is in use.
    @Test fun anActivityThatEndsLateDoesNotAnswerForTheNext() = runTest {
        screen.attach(first)
        screen.attach(second)
        val asking = async { screen.over { answer.await() } }
        runCurrent()
        screen.detach(first, closing = true)
        runCurrent()
        assertFalse(asking.isCompleted)
        assertSame<Context?>(second, wrapper.base)
        answer.complete("identity")
        assertEquals("identity", asking.await())
    }

    // Two windows of the app: the one on top closes and the one below starts
    // again, without being created.
    @Test fun theActivityBelowAnswersAgainWhenTheOneOnTopCloses() = runTest {
        screen.attach(first)
        val asking = async { screen.over { answer.await() } }
        runCurrent()
        screen.attach(second)
        screen.attach(first)
        screen.detach(second, closing = true)
        runCurrent()
        assertFalse(asking.isCompleted)
        assertSame<Context?>(first, wrapper.base)
        answer.complete("identity")
        assertEquals("identity", asking.await())
        assertEquals("asked again", screen.over { "asked again" })
    }
}

// Android's own class does nothing in tests on the computer.
private class RecordingWrapper : MutableContextWrapper(null) {
    var base: Context? = null
        private set

    override fun setBaseContext(base: Context?) {
        this.base = base
    }
}
