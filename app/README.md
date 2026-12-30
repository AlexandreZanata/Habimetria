# KMP App — Habimetria

Local-first property inspections in Compose Multiplatform. The current build
works without an account and without a server. Two optional functions use the
network on [configured Android and iOS builds](../docs/05-mobile/ios_compatibility.md): saving a concluded Report in the user's own
[Google Drive](../docs/02-product/google_drive.md) and the
[Conta do Habimetria](../docs/02-product/optional_account.md), which only
identifies the person and exists only in
[builds that configure it](../docs/05-mobile/toolchain.md#optional-account).

## Modules

```text
app/
  shared/           # pure Kotlin: local core, database, seal, PDF plan, navigation
  composeApp/       # Compose UI, Android app, iOS view controller
  baselineprofile/  # device-only startup measurements and profile journeys
  iosApp/           # iOS 16+ Xcode project, Swift host, camera, files, background work
  tools/            # checks of generated PDFs
```

The full source layout and object lifetimes are in
[KMP layout](../docs/05-mobile/kmp-layout.md); pinned versions, signing and
the release build are in [toolchain](../docs/05-mobile/toolchain.md).

## Where things are

| Area | Index |
|---|---|
| Local core: vault, journey, seal, PDF, packages, removal | [vault/local](shared/src/commonMain/kotlin/vault/local/README.md) |
| Room database, DAOs and migrations | [vault/local/db](shared/src/commonMain/kotlin/vault/local/db/README.md) |
| Saving a Report in the user's Google Drive | [vault/drive](shared/src/commonMain/kotlin/vault/drive/README.md), [its screens](composeApp/src/commonMain/kotlin/vault/ui/drive/README.md) |
| Routes, navigator and restore after restart | [vault/nav](shared/src/commonMain/kotlin/vault/nav/README.md) |
| Screens, shell and components | [vault/ui](composeApp/src/commonMain/kotlin/vault/ui/README.md) |
| Android app and its adapters | [androidMain](composeApp/src/androidMain/kotlin/vault/README.md) |
| iOS adapters of the interface | [iosMain](composeApp/src/iosMain/kotlin/vault/README.md) |
| Platform side of the local core | [Android](shared/src/androidMain/kotlin/vault/README.md), [iOS](shared/src/iosMain/kotlin/vault/README.md), [JVM](shared/src/jvmMain/README.md) |
| Certificate signing shared by Android and JVM | [jvmAndAndroidMain](shared/src/jvmAndAndroidMain/README.md) |
| Optional account: sessions with the service | [vault/account](shared/src/commonMain/kotlin/vault/account/README.md), [its screens](composeApp/src/commonMain/kotlin/vault/ui/account/README.md) |
| iOS host status | [iosApp](iosApp/README.md) |

Behavior is specified in [capture flow](../docs/02-product/capture-flow.md),
[concluded inspection](../docs/02-product/concluded_inspection.md),
[Google Drive](../docs/02-product/google_drive.md),
[local PDF contract](../docs/05-mobile/local_pdf_contract.md) and
[local store](../docs/05-mobile/local-store.md).

## How it fits together

- `HabimetriaApp` (Android) or `IosAppHost` (iOS) owns one `AppContainer` per process: database
  session, navigator, capture in progress and PDF jobs. `MainActivity` only
  lends it launchers, so rotation or the camera app never loses state.
- Screens call `LocalSession` repositories. They never call `VaultApi`.
- `AppContainer.account` is null in builds without the account, and then
  nothing mentions it. Its state lives in the process. See
  [Google sign-in](../docs/03-architecture/google_sign_in.md).
- Screens reach the Google Drive only through `DriveExport`, which queues a
  Report and returns; a system job sends it. It is null where the feature is
  not offered. See [Drive export](../docs/03-architecture/drive_export.md).
- Both native renderers draw the platform-neutral page plan from `vault/pdf`
  and embed the photos as JPEG; the stored originals never change.

## Local verification (Linux)

```bash
./gradlew :shared:jvmTest                            # local core
./gradlew :composeApp:testDebugUnitTest              # UI logic
./gradlew :composeApp:compileTestKotlinIosSimulatorArm64 # iOS and its UI tests
./gradlew :composeApp:compileKotlinIosArm64          # Kotlin for iPhone and iPad
./gradlew :composeApp:assembleDebug                  # debug APK
```

From the repository root, `make verify-mobile` checks the iOS contract and runs these tasks.
On Android,
`make verify-release` runs release lint, unit tests and the R8 bundle.
`make release-aab` and `make release-apk` produce the store files. Linking
for iOS needs Xcode on macOS.

- [Common tests](shared/src/commonTest/kotlin/vault/local/README.md) run on
  the JVM; [JVM tests](shared/src/jvmTest/kotlin/vault/local/README.md) cover
  migrations of populated databases and historical signed bytes.
- [Google Drive](composeApp/src/androidUnitTest/kotlin/vault/drive/README.md) and
  [account](composeApp/src/androidUnitTest/kotlin/vault/account/README.md) adapter
  tests run with the UI logic tests, without a phone.
- [Native PDF probes](composeApp/src/androidInstrumentedTest/kotlin/vault/pdf/README.md)
  and [PDF artifact checks](tools/README.md) need a device or emulator.
- `BulkPerformanceTest.kt` compares timings between runs on one machine;
  absolute [budgets](../docs/05-mobile/app-performance.md) are measured on the
  reference device with the release build.

## Startup measurements

`baselineprofile` measures cold start (`VaultStartupBenchmark`) and records
the start and the two other destinations (`CaptureJourneyTest`). Both wait for
the `Nova vistoria` button and fail when it is missing.

They install and drive the app on an attached device, so they run only with
`-Pvault.deviceTests=true`; without it every device task is skipped, also when
`assemble` pulls it in. Set `ANDROID_SERIAL` to one device: otherwise Gradle
uses all that are attached. The release must be signed to be installed.

```bash
ANDROID_SERIAL=<device> ./gradlew -Pvault.deviceTests=true \
  :baselineprofile:connectedBenchmarkReleaseAndroidTest
```

Recording a profile with `androidx.benchmark` 1.3.4 fails on Android 16 (it
rejects the new `pm dump-profiles` output); use an older system image or
upgrade the library first. `composeApp` does not consume a recorded profile
yet, so only the profiles of its libraries ship in the release.

## Accessibility

Actions are labeled, touch targets keep 48 dp, headings and live regions
announce titles, progress and errors, and status always pairs color with text
or shape. No operation is cancelled by inactivity. TalkBack, switch and
keyboard passes on real devices stay manual gates.
