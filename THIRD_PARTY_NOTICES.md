# Third-Party Notices

## Android application

Everything on the release runtime classpath of `app/composeApp`, plus the
bundled font and the SQLite engine inside its Android library. R8 removes code
that is not used, so the application can contain less than this list. Checked
on 2026-12-23 against:

```bash
cd app && ./gradlew :composeApp:dependencies --configuration releaseRuntimeClasspath
```

A `*` covers every artifact of that group on the classpath; `-android` and
`-jvm` variants belong to the same project. Compose Multiplatform is listed by
its release; the artifacts it brings have their own versions.

Google Play services and Google Identity Services are the only components that
are not open source. Their license is given by address, not by text. Each of
their libraries carries a `third_party_licenses.txt` with every part Google used;
in the release build of 2026-12-23 the classes R8 kept show only Guava and
Google's own SafeParcelable library, under the Apache License 2.0, and in `fido`
also Protocol Buffers, under the BSD 3-Clause License. `credentials-play-services-auth`
brings `fido`, for passkeys. Repeat that check in `mapping.txt` when a version
changes.

| Component | Version | Maven artifacts | Copyright | License |
|---|---|---|---|---|
| [AndroidX Activity](https://developer.android.com/jetpack/androidx/releases/activity) | 1.10.1 | `androidx.activity:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Annotation](https://developer.android.com/jetpack/androidx/releases/annotation) | 1.9.1, 1.5.0 | `androidx.annotation:annotation*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX AppCompat](https://developer.android.com/jetpack/androidx/releases/appcompat) | 1.2.0 | `androidx.appcompat:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Architecture Core](https://developer.android.com/jetpack/androidx/releases/arch-core) | 2.2.0 | `androidx.arch.core:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Autofill](https://developer.android.com/jetpack/androidx/releases/autofill) | 1.0.0 | `androidx.autofill:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Biometric](https://developer.android.com/jetpack/androidx/releases/biometric) | 1.1.0 | `androidx.biometric:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Collection](https://developer.android.com/jetpack/androidx/releases/collection) | 1.5.0 | `androidx.collection:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Concurrent Futures](https://developer.android.com/jetpack/androidx/releases/concurrent) | 1.1.0 | `androidx.concurrent:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Core](https://developer.android.com/jetpack/androidx/releases/core) | 1.16.0 | `androidx.core:core`, `androidx.core:core-ktx` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Core ViewTree](https://developer.android.com/jetpack/androidx/releases/core) | 1.0.0 | `androidx.core:core-viewtree` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Credentials](https://developer.android.com/jetpack/androidx/releases/credentials) | 1.6.0 | `androidx.credentials:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Custom View and Pooling Container](https://developer.android.com/jetpack/androidx/releases/customview) | 1.0.0 | `androidx.customview:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Dynamic Animation](https://developer.android.com/jetpack/androidx/releases/dynamicanimation) | 1.0.0 | `androidx.dynamicanimation:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Emoji2](https://developer.android.com/jetpack/androidx/releases/emoji2) | 1.4.0 | `androidx.emoji2:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Fragment](https://developer.android.com/jetpack/androidx/releases/fragment) | 1.5.7 | `androidx.fragment:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Graphics Path](https://developer.android.com/jetpack/androidx/releases/graphics) | 1.0.1 | `androidx.graphics:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) | 2.9.4 | `androidx.lifecycle:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Profile Installer](https://developer.android.com/jetpack/androidx/releases/profileinstaller) | 1.4.0 | `androidx.profileinstaller:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Room](https://developer.android.com/jetpack/androidx/releases/room) | 2.8.5 | `androidx.room:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Saved State](https://developer.android.com/jetpack/androidx/releases/savedstate) | 1.4.0 | `androidx.savedstate:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX SQLite](https://developer.android.com/jetpack/androidx/releases/sqlite) | 2.6.2 | `androidx.sqlite:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Startup](https://developer.android.com/jetpack/androidx/releases/startup) | 1.1.1 | `androidx.startup:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Support Libraries (cursor adapter, document file, drawer layout, interpolator, legacy utilities, loader, local broadcast manager, print, vector drawable, view pager)](https://developer.android.com/jetpack/androidx/releases/legacy) | 1.1.0, 1.0.0 | `androidx.cursoradapter:*`, `androidx.documentfile:*`, `androidx.drawerlayout:*`, `androidx.interpolator:*`, `androidx.legacy:*`, `androidx.loader:*`, `androidx.localbroadcastmanager:*`, `androidx.print:*`, `androidx.vectordrawable:*`, `androidx.viewpager:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Tracing](https://developer.android.com/jetpack/androidx/releases/tracing) | 1.2.0 | `androidx.tracing:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Transition](https://developer.android.com/jetpack/androidx/releases/transition) | 1.6.0 | `androidx.transition:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Versioned Parcelable](https://developer.android.com/jetpack/androidx/releases/versionedparcelable) | 1.1.1 | `androidx.versionedparcelable:*` | The Android Open Source Project | Apache License 2.0 |
| [AndroidX Window](https://developer.android.com/jetpack/androidx/releases/window) | 1.5.0 | `androidx.window:*` | The Android Open Source Project | Apache License 2.0 |
| [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) | 1.11.1 | `org.jetbrains.compose.*:*`, `org.jetbrains.androidx.*:*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [Google Identity Services for Android (Google ID)](https://developer.android.com/identity/sign-in/credential-manager-siwg) | 1.2.1 | `com.google.android.libraries.identity.googleid:*` | Google LLC | [Android Software Development Kit License](https://developer.android.com/studio/terms.html) |
| [Google Play services (auth, auth-api-phone, auth-base, auth-blockstore, base, basement, fido, identity-credentials, tasks)](https://developers.google.com/android/guides/setup) | 22.0.0, 21.0.0, 18.9.0, 18.5.0, 18.2.0, 18.0.10, 18.0.2, 16.4.0, 16.0.0-alpha08 | `com.google.android.gms:*` | Google LLC | [Android Software Development Kit License](https://developer.android.com/studio/terms.html) |
| [Guava (part inside Google Play services)](https://github.com/google/guava) | not informed | inside `com.google.android.gms:*` | The Guava Authors | Apache License 2.0 |
| [Guava ListenableFuture](https://github.com/google/guava) | 1.0 | `com.google.guava:listenablefuture` | The Guava Authors | Apache License 2.0 |
| [JetBrains Java Annotations](https://github.com/JetBrains/java-annotations) | 23.0.0 | `org.jetbrains:annotations` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [Jetpack Compose (animation, foundation, runtime, UI)](https://developer.android.com/jetpack/androidx/releases/compose) | 1.11.2 | `androidx.compose.animation:*`, `androidx.compose.foundation:*`, `androidx.compose.runtime:*`, `androidx.compose.ui:*` | The Android Open Source Project | Apache License 2.0 |
| [Jetpack Compose Material 3](https://developer.android.com/jetpack/androidx/releases/compose-material3) | 1.4.0 | `androidx.compose.material3:*` | The Android Open Source Project | Apache License 2.0 |
| [Jetpack Compose Material Ripple](https://developer.android.com/jetpack/androidx/releases/compose-material) | 1.9.3 | `androidx.compose.material:material-ripple*` | The Android Open Source Project | Apache License 2.0 |
| [JSpecify](https://jspecify.dev) | 1.0.0 | `org.jspecify:*` | The JSpecify Authors | Apache License 2.0 |
| [Kotlin Standard Library](https://github.com/JetBrains/kotlin) | 2.3.20, 1.9.0, 1.8.0 | `org.jetbrains.kotlin:*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [kotlinx-io](https://github.com/Kotlin/kotlinx-io) | 0.6.0 | `org.jetbrains.kotlinx:kotlinx-io-*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 1.10.2 | `org.jetbrains.kotlinx:kotlinx-coroutines-*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | 1.8.1 | `org.jetbrains.kotlinx:kotlinx-serialization-*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [Ktor Client](https://github.com/ktorio/ktor) | 3.0.3 | `io.ktor:*` | JetBrains s.r.o. and contributors | Apache License 2.0 |
| [Manrope](https://github.com/googlefonts/manrope) | 4.504 | font files | 2018 The Manrope Project Authors | SIL Open Font License 1.1 |
| [Material Icons](https://github.com/google/material-design-icons) | 1.7.6 | `androidx.compose.material:material-icons-*` | The Android Open Source Project | Apache License 2.0 |
| [Okio](https://github.com/square/okio) | 3.9.0 | `com.squareup.okio:*` | Square, Inc. | Apache License 2.0 |
| [Protocol Buffers for Java (part inside Google Play services)](https://github.com/protocolbuffers/protobuf) | not informed | inside `com.google.android.gms:play-services-fido` | Google Inc. | BSD 3-Clause License |
| [SLF4J API](https://www.slf4j.org) | 2.0.16 | `org.slf4j:*` | QOS.ch Sarl (Switzerland) | MIT License |
| [SQLite](https://www.sqlite.org/copyright.html) | 3.50.1 | inside `androidx.sqlite:sqlite-bundled` | None: dedicated to the public domain by its authors | Public domain |
| [ZXing Core](https://github.com/zxing/zxing) | 3.5.3 | `com.google.zxing:*` | ZXing authors | Apache License 2.0 |

The same inventory, with the full license texts, ships inside the app and is
read by `Ajustes > Licenças`:
[licenses.txt](app/composeApp/src/commonMain/composeResources/files/licenses.txt).
Its blocks are separated by a line containing only `---`. A component block has
exactly four lines: name and version, copyright holder, license name and URL.
License texts come last, one block each: the license name, an empty line and
the text. Update both files in the change that adds, removes or upgrades a
dependency.

License texts online: [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0),
[BSD 3-Clause License](https://opensource.org/license/bsd-3-clause),
[MIT License](https://opensource.org/license/mit),
[SIL Open Font License 1.1](https://openfontlicense.org).

## Manrope

Copyright 2018 The Manrope Project Authors
(https://github.com/googlefonts/manrope).

Manrope is bundled as static TTF weights in
`app/composeApp/src/commonMain/composeResources/font/` and
`backend/internal/httpapi/panelweb/assets/fonts/`. Manrope is licensed
under the SIL Open Font License 1.1. The full license text ships with
the font files as `OFL.txt`.

## Outside this list

Build and test tools are not distributed with the application. The iOS build
uses the Darwin engine of Ktor and other native variants and needs its own
review before release. The Go modules of the server are listed in
`backend/go.mod`; the server is not distributed with the application.
