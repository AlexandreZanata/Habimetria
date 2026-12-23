package vault.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Records the code that runs on a cold start and on the first visit to each
// destination. Creates no inspection and opens no camera. Needs a
// rooted/userdebug device or emulator:
//   ANDROID_SERIAL=<device> ./gradlew -Pvault.deviceTests=true \
//     :baselineprofile:connectedNonMinifiedReleaseAndroidTest \
//     -Pandroid.testInstrumentationRunnerArguments.class=vault.baselineprofile.CaptureJourneyTest
@RunWith(AndroidJUnit4::class)
class CaptureJourneyTest {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(TARGET_PACKAGE, includeInStartupProfile = true) { openHome() }

    @Test
    fun destinations() = rule.collect(TARGET_PACKAGE) {
        openHome()
        // An empty Home may have nothing to scroll.
        device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 1f)
        waitFor(By.text("Imóveis")).click()
        device.waitForIdle()
        waitFor(By.text("Ajustes")).click()
        device.waitForIdle()
    }
}
