# Toolchain — Pins, Release Build and Signing

Host: Linux, JDK 21 Temurin, Gradle 8.14.3. Audits: 2026-09-30 (L0),
2026-12-23 (local-only release, Google Drive and optional account).

## Pinned (source: `app/gradle/libs.versions.toml`)

- Kotlin `2.3.10`, Compose Multiplatform `1.11.1`, AGP `8.13.2`.
- `compileSdk 36`, `targetSdk 36`, `minSdk 26`, Java 17.
- Ktor `3.0.3`, coroutines `1.10.2`, serialization `1.8.1`, okio `3.9.0`.
- Room `2.8.5`, sqlite-bundled `2.6.2`, KSP `2.3.10`, ZXing core `3.5.3`.
- Google Drive, Android only: `play-services-auth` `22.0.0` (permission),
  `kotlinx-coroutines-play-services` `1.10.2` and `ktor-client-android` `3.0.3`
  (the HTTPS stack of the phone). The Drive client library is not used.
- Optional account, Android only: `androidx.credentials` `1.6.0` with
  `credentials-play-services-auth`, and `googleid` `1.2.1`.
- CameraX, WorkManager and `lifecycle-process` were removed: the system camera
  app takes the photos, and the only background work is one `JobScheduler` job.

## iPhone and iPad

The [iOS 16+ host](../../app/iosApp/README.md) uses Swift 5 language mode,
Xcode 16 or later on Apple silicon and a static Kotlin/Native framework.
Ktor Darwin 3.0.3, AuthenticationServices, Security, BackgroundTasks and
URLSession supply the native side of Drive and account access.
See the [compatibility contract](ios_compatibility.md) for manual checks.

## Commands

| Command | Result |
|---|---|
| `make verify-mobile` | shared and UI tests, Kotlin for iOS, debug APK |
| `make verify-ios-macos` | Xcode simulator build and resource checks |
| `make build-ios-device` | ARM64 iOS Release build without signing |
| `make archive-ios` | signed archive with the owner's Apple account |
| `make verify-release` | release lint, release unit tests, R8 bundle; also in CI |
| `make release-aab` | bundle for the store, `app/composeApp/build/outputs/bundle/release/` |
| `make release-apk` | the same build as an APK, to install on a test phone |

The last two sign when the key below is configured. Otherwise the output is
unsigned and the build says `release build is UNSIGNED`. A partly configured
key stops the build and names what is missing.

## Version and application id

| Gradle property | Default | Rule |
|---|---|---|
| `vault.versionCode` | `3` | Must grow with every upload, even a rejected one |
| `vault.versionName` | `1.0.0` | Shown to the user and in `Sobre` |
| `vault.applicationId` | `br.app.comerc.habimetria` | **Permanent after the first upload** |
| `vault.privacyPolicyUrl` | empty | `https://habimetria.comerc.app.br/privacidade/` once [published](../../store/site/README.md); opened from `Privacidade` and required by Play inside the app. While empty the entry is hidden and the release build says so |
| `vault.googleDrive` | `true` | Saving in the user's Google Drive, see below |
| `vault.accountOrigin` | empty | Address of the [optional account](#optional-account): `https`, lower case, no path |
| `vault.googleServerClientId` | empty | Google's id of the **Web** client; together with the origin or not at all |
| `vault.withoutAccount` | `false` | `true` lets a signed bundle go without the account, on purpose |

Example: `make release-apk ARGS="-Pvault.versionCode=5 -Pvault.versionName=1.0.1"`.
A signed bundle needs more: see [optional account](#optional-account).
After a release, raise the defaults in `app/composeApp/build.gradle.kts`.

The application id follows `comerc.app.br`, a domain of the owner, chosen on
2026-12-23. It can still change until the first upload; afterwards the store
never allows it: another id is another app, without the installed base, the
reviews or the data already on the phones. Only the id carries the domain. The
code namespace stays `vault.app` and the FileProvider authority follows the id.

Builds made before that change had the id `vault.app`. A phone that has one keeps
it as a second app, with its own Inspections: nothing moves to the new one. Share the
Reports still needed from the old app before uninstalling it.

## Google Drive

How it works: [Drive export](../03-architecture/drive_export.md). It connects
only after the owner's [setup](../../store/google_drive_setup.md); every
release build prints a reminder. Permissions, all granted at install, are in
`src/androidDrive/AndroidManifest.xml` with the upload job:

| Permission | Why |
|---|---|
| `INTERNET` | Sends a Report to the user's own Google Drive after a tap |
| `ACCESS_NETWORK_STATE` | Since Android 14 a job that waits for a network needs it |
| `RECEIVE_BOOT_COMPLETED` | A job kept across restarts of the phone needs it |

`-Pvault.googleDrive=false` does not merge that file and hides the feature, its
permissions and its job. Only `true` and `false` are accepted. The library code
stays in the bundle, where nothing calls it. When an update turns the feature
off, a job still waiting on a phone never runs, because the system finds no
service for it, and the stored queue stays until everything is erased.

Of the components of Google's libraries, the main manifest removes
`SignInHubActivity` and `RevocationBoundService` (exported): they serve the
retired Google Sign-In API, which neither feature uses. `GoogleApiActivity`, not
exported, stays: Google's code opens it when it needs something from the user.

## Optional account

How it works: [Google sign-in](../03-architecture/google_sign_in.md). Nothing of
it appears until both properties are set; one alone, or one in another format,
stops the build and says why. They are public values, not secrets. The owner
makes the two OAuth clients in the [setup](../../store/google_drive_setup.md). The
bundle for the store, with the id of the Web client in place of the example:

```bash
make release-aab ARGS="-Pvault.accountOrigin=https://habimetria.comerc.app.br \
  -Pvault.googleServerClientId=1-example.apps.googleusercontent.com \
  -Pvault.privacyPolicyUrl=https://habimetria.comerc.app.br/privacidade/"
```

- A signed bundle without the policy address, or without the account and without
  `-Pvault.withoutAccount=true`, stops before it is built: the forms of the store
  promise both. An unsigned bundle and an APK only say what is missing.
- The origin must serve both the API, at `/api/v1/*`, and the pages `/termos/`,
  `/privacidade/` and `/excluir-conta/`, which the app opens. An origin with only the
  API breaks the three links. Changing it makes every saved session useless.
- The only permission is `INTERNET`, in `src/androidAccount/AndroidManifest.xml`.
  A build with neither the account nor the Drive has no network permission.
- `androidx.credentials` brings `androidx.biometric` with `USE_BIOMETRIC` and
  `USE_FINGERPRINT`, for passwords and passkeys that the app never uses. The main
  manifest removes both in every build.
- The libraries add a service, `CredentialProviderMetadataHolder`, and the
  activities `HiddenActivity` and `IdentityCredentialApiHiddenActivity`. None is
  exported. They stay, unused, in builds without the account, as the code does.

## Upload key

The owner signs what goes to the store with an upload key that is never in this
repository. How to create, keep, configure and check it:
[upload key](upload_key.md).

## Shrinking

R8 and resource shrinking are on. Room, kotlinx.serialization, Ktor, the
Google libraries and the bundled SQLite ship their own keep rules, so
`proguard-rules.pro` holds only exceptions, each with its reason.
`mapping.txt` goes inside the bundle, where Play uses it to read crash reports;
it stays in `build/` and out of git. Keep a copy of the one of each published
version. The symbols of SQLite, the only native code, stay out of the bundle: they
weigh 2.5 MB, reach no phone, and Play takes them apart, in the page of the bundle.

## Backup and device transfer

Android copies nothing to the cloud or to a new phone (`allowBackup="false"` and
`res/xml/data_extraction_rules.xml`, because since Android 12 some
manufacturers transfer data between phones even with `allowBackup="false"`).

The key that signs concluded Inspections is created in this phone's Keystore
and cannot leave it. A transferred database would open on the new phone, but
this app would refuse to issue Reports for those Inspections, and photos and
database could arrive incomplete. An empty app is honest; a half-restored one
is not. The user keeps copies by sharing the PDF or the ZIP, or by saving a
Report in Google Drive, and the app says so. A user-made backup file that
restores completely is a separate feature.

## Measured on 2026-12-23 (interface still in progress)

Repeat on the final build; these numbers are not a store-signed size.

- APK with all four architectures 6.9 MB, bundle 9.5 MB (4 MB of it is
  `mapping.txt`); budget 15 MB per download. Google Drive, with its screens
  and libraries, added 0.2 MB to the APK and 0.4 MB to the bundle. With the
  libraries of the account the APK has 7.3 MB, whether it is on or off.
- Merged release permissions: `ACCESS_FINE_LOCATION`,
  `ACCESS_COARSE_LOCATION` and `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
  a signature-only permission of the app itself added by AndroidX Core. With
  Google Drive on, also the three permissions listed above; with only the account
  on, also `INTERNET`. Read with `aapt2 dump permissions` in the four builds.
- Native libraries (`libsqliteJni.so`, `libandroidx.graphics.path.so`) have
  `0x4000` load alignment in every architecture and pass
  `zipalign -c -P 16`: ready for 16 KB pages.

## Lint

`app/composeApp/lint.xml` lists accepted findings, each with its reason. There
is no baseline file and no blanket suppression. Release builds print one line
starting with `e:` about the metadata of `googleid` `1.2.1`: the Kotlin inside
this lint is older than the library's. It fails nothing; the app's compiler reads it.

## Not verified on Linux

- Xcode/Swift toolchain: absent. iOS host assembly, Swift compilation,
  framework export and simulator/device tests require macOS. See
  `app/iosApp/README.md`.
- Baseline Profiles, cold start and the journey on the signed release build
  need a device.

## Policy

- Do not copy version promises from older roadmaps unchecked.
- Bump pins only with a fresh audit entry here, updated
  `THIRD_PARTY_NOTICES.md` and `licenses.txt`, and green checks.
