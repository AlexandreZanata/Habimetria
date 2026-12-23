# Toolchain — Pins, Release Build and Signing

Host: Linux, JDK 21 Temurin, Gradle 8.14.3. Audits: 2026-09-30 (L0),
2026-12-23 (local-only release) and 2026-12-23 (Google Drive).

## Pinned (source: `app/gradle/libs.versions.toml`)

- Kotlin `2.3.10`, Compose Multiplatform `1.11.1`, AGP `8.13.2`.
- `compileSdk 36`, `targetSdk 36`, `minSdk 26`, Java 17.
- Ktor `3.0.3`, coroutines `1.10.2`, serialization `1.8.1`, okio `3.9.0`.
- Room `2.8.5`, sqlite-bundled `2.6.2`, KSP `2.3.10`, ZXing core `3.5.3`.
- Google Drive, Android only: `play-services-auth` `22.0.0` (permission),
  `kotlinx-coroutines-play-services` `1.10.2` and `ktor-client-android` `3.0.3`
  (the HTTPS stack of the phone). The Drive client library is not used.
- CameraX, WorkManager and `lifecycle-process` were removed: the system camera
  app takes the photos, and the only background work is one `JobScheduler` job.

## Commands

| Command | Result |
|---|---|
| `make verify-mobile` | shared and UI tests, Kotlin for iOS, debug APK |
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

Example: `make release-aab ARGS="-Pvault.versionCode=4 -Pvault.versionName=1.0.1"`.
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

`-Pvault.googleDrive=false` does not merge that file and hides the feature:
no network permission and no job. Only `true` and `false` are accepted. The
library code stays in the bundle, where nothing calls it. When an update turns
the feature off, a job still waiting on a phone never runs, because the system
finds no service for it, and the stored queue stays until everything is erased.

The Google libraries add no permission. Of their components, the main manifest
removes `SignInHubActivity` and `RevocationBoundService` (exported): they serve
Google Sign-In, which the app does not use. `GoogleApiActivity`, not exported,
stays: Google's code opens it when its services need something from the user.

## Upload key

Google Play App Signing keeps the key that signs what users install. The owner
keeps only the *upload* key, which proves that a bundle comes from them.

Create it once, outside the repository, on a trusted computer:

```bash
mkdir -p ~/habimetria-keys && chmod 700 ~/habimetria-keys
keytool -genkeypair -keystore ~/habimetria-keys/upload.p12 -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Habimetria"
```

`keytool` asks for one password; PKCS12 uses it for the store and the key. The
`-dname` text is public in every signed file, so keep personal data out of it.

Store it in two places that do not fail together: the `.p12` file in an
encrypted backup off this computer, and the password in a password manager.
Never send either by e-mail or chat, and never commit them: this repository is
public. `*.jks`, `*.keystore`, `*.p12`, `*.pfx` and `keystore.properties` are
ignored, and `make secrets` fails if one is tracked. A lost upload key can be
replaced through Play Console support; a leaked one must be replaced at once.

Configure it with environment variables:

```bash
export HABIMETRIA_KEYSTORE_FILE=$HOME/habimetria-keys/upload.p12
export HABIMETRIA_KEY_ALIAS=upload
read -rs HABIMETRIA_KEYSTORE_PASSWORD && export HABIMETRIA_KEYSTORE_PASSWORD
export HABIMETRIA_KEY_PASSWORD=$HABIMETRIA_KEYSTORE_PASSWORD
make release-aab
```

or with `vault.signing.storeFile`, `vault.signing.storePassword`,
`vault.signing.keyAlias` and `vault.signing.keyPassword` in the owner's
`~/.gradle/gradle.properties`, never in the one of this repository. The
environment wins. Use an absolute path. CI has no key and publishes nothing.

Check a signed file before uploading:

```bash
jarsigner -verify app/composeApp/build/outputs/bundle/release/composeApp-release.aab
$ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs \
  app/composeApp/build/outputs/apk/release/composeApp-release.apk
```

## Shrinking

R8 and resource shrinking are on. Room, kotlinx.serialization, Ktor, the
Google libraries and the bundled SQLite ship their own keep rules, so
`proguard-rules.pro` holds only exceptions, each with its reason.
`mapping.txt` goes inside the bundle, where Play uses it to read crash reports;
it stays in `build/` and out of git. Keep a copy of the one of each published
version.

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

- APK with all four architectures 6.9 MB, bundle 11.5 MB (it carries symbols
  and `mapping.txt`); budget 15 MB per download. Google Drive, with its screens
  and libraries, added 0.2 MB to the APK and 0.4 MB to the bundle.
- Merged release permissions: `ACCESS_FINE_LOCATION`,
  `ACCESS_COARSE_LOCATION` and `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`,
  a signature-only permission of the app itself added by AndroidX Core. With
  Google Drive on, also the three permissions listed above.
- Native libraries (`libsqliteJni.so`, `libandroidx.graphics.path.so`) have
  `0x4000` load alignment in every architecture and pass
  `zipalign -c -P 16`: ready for 16 KB pages.

## Lint

`app/composeApp/lint.xml` lists accepted findings, each with its reason. There
is no baseline file and no blanket suppression.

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
