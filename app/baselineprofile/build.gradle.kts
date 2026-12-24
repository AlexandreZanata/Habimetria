plugins {
    alias(libs.plugins.kotlin.android)
    id("com.android.test")
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "vault.baselineprofile"
    compileSdk = 36

    defaultConfig {
        minSdk = 28
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Same property and default as composeApp/build.gradle.kts.
        val target = providers.gradleProperty("vault.applicationId").getOrElse("br.app.comerc.habimetria")
        buildConfigField("String", "TARGET_PACKAGE", "\"$target\"")
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":composeApp"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

// The plugin hooks its device runs into `assemble`, which would install and
// drive the app on whatever phone or emulator is attached. They run only when
// asked for with -Pvault.deviceTests=true.
val deviceTests = providers.gradleProperty("vault.deviceTests").map { it == "true" }.orElse(false)
tasks.matching { it.name.startsWith("connected") || it.name.startsWith("collect") }.configureEach {
    onlyIf("needs -Pvault.deviceTests=true") { deviceTests.get() }
}

dependencies {
    implementation(libs.benchmark.macro)
    implementation(libs.uiautomator)
    implementation(libs.test.junit)
    implementation(libs.test.ext.junit)
}
