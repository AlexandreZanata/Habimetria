plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.android.application)
}

// Release identity and signing never live in the repository. How to set them:
// docs/05-mobile/toolchain.md, "Release build".
fun buildValue(property: String, default: String) = providers.gradleProperty(property).getOrElse(default)

fun signingValue(environment: String, property: String) =
    providers.environmentVariable(environment).orElse(providers.gradleProperty(property)).orNull?.takeIf { it.isNotBlank() }

val uploadKey = mapOf(
    "HABIMETRIA_KEYSTORE_FILE" to signingValue("HABIMETRIA_KEYSTORE_FILE", "vault.signing.storeFile"),
    "HABIMETRIA_KEYSTORE_PASSWORD" to signingValue("HABIMETRIA_KEYSTORE_PASSWORD", "vault.signing.storePassword"),
    "HABIMETRIA_KEY_ALIAS" to signingValue("HABIMETRIA_KEY_ALIAS", "vault.signing.keyAlias"),
    "HABIMETRIA_KEY_PASSWORD" to signingValue("HABIMETRIA_KEY_PASSWORD", "vault.signing.keyPassword"),
)
val releaseIsSigned = uploadKey.values.all { it != null }
require(releaseIsSigned || uploadKey.values.all { it == null }) {
    "Release signing is incomplete. Missing: " + uploadKey.filterValues { it == null }.keys.joinToString()
}

// Public page of store/pt-BR/privacy_policy.md, opened from Privacidade. Google
// Play asks for the same address in the listing and inside the app.
val privacyPolicyUrl = buildValue("vault.privacyPolicyUrl", "").trim()
require(privacyPolicyUrl.isEmpty() || Regex("https://[A-Za-z0-9._~:/?#@!$()*+,;=%-]+").matches(privacyPolicyUrl)) {
    "vault.privacyPolicyUrl must be an https address"
}

// Saving Reports in the user's Google Drive, with its permissions and its job:
// docs/05-mobile/toolchain.md, "Google Drive".
val googleDrive = buildValue("vault.googleDrive", "true").toBooleanStrict()

// The optional account. Both values are public and belong to the owner, so
// there is no default; without them the app has no account and nothing that
// mentions it: docs/05-mobile/toolchain.md, "Optional account".
val accountValues = listOf("vault.accountOrigin", "vault.googleServerClientId").associateWith { buildValue(it, "").trim() }
val withAccount = accountValues.values.all { it.isNotEmpty() }
require(withAccount || accountValues.values.all { it.isEmpty() }) {
    "The optional account needs both values. Missing: " + accountValues.filterValues { it.isEmpty() }.keys.joinToString()
}
val accountOrigin = accountValues.getValue("vault.accountOrigin")
val googleServerClientId = accountValues.getValue("vault.googleServerClientId")
require(!withAccount || Regex("https://[a-z0-9]([a-z0-9.-]*[a-z0-9])?(:[0-9]{1,5})?").matches(accountOrigin)) {
    "vault.accountOrigin must be an https origin in lower case, without a path and without a final slash"
}
require(!withAccount || Regex("[0-9]+-[a-z0-9]+\\.apps\\.googleusercontent\\.com").matches(googleServerClientId)) {
    "vault.googleServerClientId must be the id of the Web client, which ends in .apps.googleusercontent.com"
}

// A signed bundle goes to the store, whose forms promise both. Unsigned ones
// and APKs may miss them: the text at the end of this file says so.
val accountLeftOut = buildValue("vault.withoutAccount", "false").toBooleanStrict()
gradle.taskGraph.whenReady {
    if (!releaseIsSigned || !hasTask("${project.path}:bundleRelease")) return@whenReady
    require(privacyPolicyUrl.isNotEmpty()) { "A signed bundle needs vault.privacyPolicyUrl" }
    require(withAccount || accountLeftOut) {
        "A signed bundle needs vault.accountOrigin and vault.googleServerClientId, or vault.withoutAccount=true to leave the account out"
    }
}

kotlin {
    androidTarget()
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "HabimetriaKit"
            isStatic = true
            binaryOption("bundleId", "br.app.comerc.habimetria.kit")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.okio)
            implementation(libs.ktor.client.core)
        }
        androidMain.dependencies {
            implementation(libs.activity.compose)
            implementation(libs.zxing.core)
            implementation(libs.play.services.auth)
            implementation(libs.coroutines.play.services)
            implementation(libs.ktor.client.android)
            implementation(libs.credentials)
            implementation(libs.credentials.play.services)
            implementation(libs.googleid)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}

android {
    namespace = "vault.app"
    compileSdk = 36
    defaultConfig {
        applicationId = buildValue("vault.applicationId", "br.app.comerc.habimetria")
        minSdk = 26
        targetSdk = 36
        testInstrumentationRunner = buildValue("vault.testRunner", "vault.pdf.PdfDeviceRunner")
        versionCode = buildValue("vault.versionCode", "3").toInt()
        versionName = buildValue("vault.versionName", "1.0.0")
        // Resources, not BuildConfig: that class would bring a Java step and
        // a second bytecode level into a Kotlin-only module.
        resValue("string", "privacy_policy_url", privacyPolicyUrl)
        resValue("bool", "google_drive", googleDrive.toString())
        resValue("string", "account_origin", accountOrigin)
        resValue("string", "google_server_client_id", googleServerClientId)
    }
    // Library texts in other languages would only add download size.
    androidResources { localeFilters += listOf("en", "pt", "pt-rBR") }
    signingConfigs {
        if (releaseIsSigned) create("release") {
            storeFile = file(uploadKey.getValue("HABIMETRIA_KEYSTORE_FILE")!!)
            storePassword = uploadKey.getValue("HABIMETRIA_KEYSTORE_PASSWORD")
            keyAlias = uploadKey.getValue("HABIMETRIA_KEY_ALIAS")
            keyPassword = uploadKey.getValue("HABIMETRIA_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // The only native code is SQLite, whose symbols weigh a fourth of the
            // bundle and reach no phone. Play takes them apart from it.
            ndk.debugSymbolLevel = "NONE"
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    lint { lintConfig = file("lint.xml") }
    // Tests on the computer have no Android: the log and the text checks of
    // Google's library answer with empty values there.
    testOptions { unitTests.isReturnDefaultValues = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Each feature brings its own permissions, and the Drive its upload job. A
// build with neither has no network permission.
androidComponents {
    onVariants { variant ->
        if (googleDrive) variant.sources.manifests.addStaticManifestFile("src/androidDrive/AndroidManifest.xml")
        if (withAccount) variant.sources.manifests.addStaticManifestFile("src/androidAccount/AndroidManifest.xml")
    }
}

// Lifecycle tasks run on every build, so the state is never left unsaid.
tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    val state = if (releaseIsSigned) "signed with the configured upload key" else
        "UNSIGNED: set the HABIMETRIA_KEYSTORE_* and HABIMETRIA_KEY_* values to sign it"
    val task = name
    val policy = if (privacyPolicyUrl.isNotEmpty()) "privacy policy: $privacyPolicyUrl" else
        "NO PRIVACY POLICY ADDRESS: set vault.privacyPolicyUrl before a store upload"
    val drive = if (googleDrive) "ON: the OAuth client of this application id and signature must exist, see store/google_drive_setup.md" else
        "OFF: built without it, its permissions and its upload job"
    val account = if (withAccount) "ON at $accountOrigin: the service and both OAuth clients must exist, see store/google_drive_setup.md" else
        "OFF: set vault.accountOrigin and vault.googleServerClientId to offer it"
    val network = if (googleDrive || withAccount) "the app may use the internet" else "the app has NO network permission"
    doLast {
        println("$task: release build is $state.\n$task: $policy.\n$task: Google Drive is $drive.")
        println("$task: optional account is $account.\n$task: $network.")
    }
}
