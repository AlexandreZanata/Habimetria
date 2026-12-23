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

kotlin {
    androidTarget()
    iosArm64()
    iosSimulatorArm64()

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
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    namespace = "vault.app"
    compileSdk = 36
    defaultConfig {
        applicationId = buildValue("vault.applicationId", "vault.app")
        minSdk = 26
        targetSdk = 36
        testInstrumentationRunner = buildValue("vault.testRunner", "vault.pdf.PdfDeviceRunner")
        versionCode = buildValue("vault.versionCode", "3").toInt()
        versionName = buildValue("vault.versionName", "1.0.0")
        // Resources, not BuildConfig: that class would bring a Java step and
        // a second bytecode level into a Kotlin-only module.
        resValue("string", "privacy_policy_url", privacyPolicyUrl)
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
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    lint { lintConfig = file("lint.xml") }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Lifecycle tasks run on every build, so the state is never left unsaid.
tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    val state = if (releaseIsSigned) "signed with the configured upload key" else
        "UNSIGNED: set the HABIMETRIA_KEYSTORE_* and HABIMETRIA_KEY_* values to sign it"
    val task = name
    val policy = if (privacyPolicyUrl.isNotEmpty()) "privacy policy: $privacyPolicyUrl" else
        "NO PRIVACY POLICY ADDRESS: set vault.privacyPolicyUrl before a store upload"
    doLast { println("$task: release build is $state.\n$task: $policy.") }
}
