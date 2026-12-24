package vault.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

private const val SCREEN_WAIT_MS = 10_000L

// Follows -Pvault.applicationId, so a renamed app is still the one measured.
internal const val TARGET_PACKAGE = BuildConfig.TARGET_PACKAGE

// Home is ready when its pinned button is on screen.
internal fun MacrobenchmarkScope.openHome() {
    pressHome()
    startActivityAndWait()
    waitFor(By.text("Nova vistoria"))
}

// A missing label fails the run: a silent timeout would record a profile or
// a measurement of the wrong screen.
internal fun MacrobenchmarkScope.waitFor(selector: BySelector): UiObject2 =
    checkNotNull(device.wait(Until.findObject(selector), SCREEN_WAIT_MS)) { "Not on screen: $selector" }
