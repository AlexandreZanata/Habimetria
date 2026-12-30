# Habimetria for iPhone and iPad

The [Xcode project](Habimetria.xcodeproj/project.pbxproj) and its
[shared scheme](Habimetria.xcodeproj/xcshareddata/xcschemes/Habimetria.xcscheme)
build an iOS 16+ UIKit app on Apple silicon. The Swift host loads
`HabimetriaKit`, a static Kotlin/Native framework compiled from `:composeApp`.
It includes the Compose Multiplatform screens, the local core and the iOS
adapters. No Android runtime, WebView, server or account is needed to inspect.

## Build and run

1. On a Mac install Xcode 26.2, the iOS SDK and an ARM64 simulator,
   and use JDK 21. Open `app/iosApp/Habimetria.xcodeproj`. Select the
   `Habimetria` scheme and an iPhone or iPad simulator. Run from Xcode.
2. [Config.xcconfig](Config.xcconfig) sets the bundle ID, deployment target
   and framework search path. The first build phase runs
   [build_framework.sh](build_framework.sh) before Swift. It uses the
   [Kotlin direct integration](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html)
   task to compile the right architecture and bundle Compose resources.
   A first build needs network access to download dependencies. The Compose
   framework references `UIViewLayoutRegion`, which the Xcode 16 SDK cannot
   link. The SDK used to build the app is separate from the deployment target.
3. On a physical device choose a team in Signing & Capabilities or set
   `DEVELOPMENT_TEAM` in the ignored `app/iosApp/Local.xcconfig`. Keep
   credentials, certificates and provisioning profiles outside Git.

From the repository root:

| Command | Output |
|---|---|
| `make verify-ios-contract` | [Host configuration tests](check_contract.py), any OS with Python 3 and Bash |
| `make verify-mobile` | Android tests and APK, shared tests, Kotlin compilation for both iOS targets |
| `make verify-ios-macos` | Simulator build and resource checks, `app/iosApp/build/Habimetria-Simulator-arm64.zip` |
| `make build-ios-device` | Unsigned Release compilation and link, for build verification only |
| `make archive-ios` | Signed `app/iosApp/build/Habimetria.xcarchive` with the configured team, local by default |

[build_ios.sh](build_ios.sh) runs Xcode. The [GitHub macOS job](../../.github/workflows/ios.yml)
builds the simulator and unsigned device targets for app pull requests.
After the simulator build, [launch.py](tests/launch.py) creates private,
disposable iPhone and iPad simulators. It checks process survival, the
database and a live system appearance change. [Appearance.swift](tests/Appearance.swift)
checks screenshots of the first launch and the saved System and Dark
settings. The test writes preferences while the process is stopped.
For the live switch from dark to light, it allows up to 30 seconds
for the same process to draw the new colors after a single system change.
It does not operate the Settings UI. The workflow preserves the eight
frames separately for seven days. Reproduce it on a Mac by running
`python3 app/iosApp/tests/launch.py` after `make verify-ios-macos`.
The job also runs the [native camera and picker tests](../composeApp/src/iosTest/kotlin/vault/ui/IosCaptureBridgeTest.kt)
with simulated provider replies and temporary files.

A successful simulator job attaches the ZIP to that run. Unzip and drag the
app onto a running Apple silicon simulator. It cannot be installed on a phone.

## Optional Google setup

The default build omits both integrations. Add only public build settings
to `Local.xcconfig` after [creating the clients](../../store/google_drive_setup.md#ios).

- `GOOGLE_IOS_CLIENT_ID` and `GOOGLE_REVERSED_CLIENT_ID` enable Drive.
  They come from the iOS OAuth client for the exact bundle ID. The reversed
  value is its callback scheme.
- `GOOGLE_WEB_CLIENT_ID` enables the optional account. Use the same Web
  client configured on the account service. The service origin defaults to
  the existing Habimetria site.
- Set neither ID to a client secret. No credential is needed for the local
  product. Missing or inconsistent combinations fail the pre-build check.

## Before App Store distribution

Reserve the bundle ID in the Apple Developer account. Confirm the team,
product name, version and a new build number. Have the updated
[privacy texts](../../store/README.md) reviewed and published. Check the
public page on the device. Only then add the following line to
`Local.xcconfig` for this address (the empty expansion preserves the two
slashes in Xcode build settings).

```xcconfig
HABIMETRIA_PRIVACY_POLICY_URL = https:/$()/habimetria.comerc.app.br/privacidade/
```

The app always has the in-app privacy explanation. An unconfigured build
hides the external link and warns on archive. Confirm the link from
`Ajustes > Privacidade` before distribution. Open the archive in Organizer,
validate it, then use Distribute App for TestFlight or App Store Connect.
An archive does not publish anything by itself.

Review [Apple's login rules](https://developer.apple.com/app-store/review/guidelines/#login-services)
before enabling Google for the primary app account. The current server
accepts Google only. If an equivalent login is required, use the local
configuration until that service is available. Drive has independent consent.
Review the [privacy manifest](PrivacyInfo.xcprivacy) and App Store privacy
answers against the actual build. [privacy.py](privacy.py) generates the
manifest and Info.plist from the tracked templates. Only account builds
declare account data. Only Drive builds declare background processing and
a Google callback.
Verify the compiled privacy report in Organizer.

Complete the [compatibility checks](../../docs/05-mobile/ios_compatibility.md)
on iPhone and iPad. Device, visual PDF, iOS and user acceptance are manual.
No store submission, signing or approval follows from a source release.

## Host files

- [iOSApp.swift](iOSApp.swift) and [ContentView.swift](ContentView.swift)
  own process startup, retry, scene, status bar and native appearance.
- [Info.plist](Info.plist) configures scenes, usage messages, Google and the
  background task. [Assets.xcassets](Assets.xcassets/Contents.json) contains
  [Marfim](Assets.xcassets/Marfim.colorset/Contents.json) and the
  [icon catalog](Assets.xcassets/AppIcon.appiconset/Contents.json) with
  [AppIcon.png](Assets.xcassets/AppIcon.appiconset/AppIcon.png), rendered
  from the [store vector](../../store/pt-BR/images/icon.svg).
- [SwiftCamera.swift](SwiftCamera.swift), [CameraViewController.swift](CameraViewController.swift)
  and [CameraSession.swift](CameraSession.swift) provide the viewfinder and JPEG capture.
- [SwiftFiles.swift](SwiftFiles.swift) imports from Files or Photos.
  [SwiftDocuments.swift](SwiftDocuments.swift) opens and shares named copies.
  A cancellable native dialog identifies the file while a copy is prepared.
  Overlapping requests ask the user to choose again before any file is shared.
- [Background](Background/README.md) schedules Drive uploads.
- [Kotlin UI adapters](../composeApp/src/iosMain/kotlin/vault/README.md)
  and [local core](../shared/src/iosMain/kotlin/vault/README.md) connect to
  the same repositories and navigation as Android.
