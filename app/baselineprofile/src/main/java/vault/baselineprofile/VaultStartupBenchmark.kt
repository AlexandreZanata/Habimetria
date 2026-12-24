package vault.baselineprofile

import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Reference-device gate for the U11 cold-start budget (release APK,
// median timeToInitialDisplayMs <= 2000ms read from the benchmark
// report). Compiles on Linux; executes only on the reference device
// (device + release gate, never CI):
//   ./gradlew :composeApp:assembleRelease
//   ANDROID_SERIAL=<device> ./gradlew -Pvault.deviceTests=true \
//     :baselineprofile:connectedBenchmarkReleaseAndroidTest \
//     -Pandroid.testInstrumentationRunnerArguments.class=vault.baselineprofile.VaultStartupBenchmark
@RunWith(AndroidJUnit4::class)
class VaultStartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStart() = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        iterations = 5,
        startupMode = StartupMode.COLD,
    ) { openHome() }
}
