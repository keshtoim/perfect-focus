plugins {
    id("com.android.application") version "9.0.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20"
}

android {
    namespace = "com.keshtoim.perfectfocus"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.keshtoim.perfectfocus"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "0.1.4"
    }

    val signingDir = file("${System.getProperty("user.home")}/.android/perfect-focus")
    val releaseStore = signingDir.resolve("release.p12")
    val passwordFile = signingDir.resolve("password.txt")
    if (releaseStore.isFile && passwordFile.isFile) {
        val releaseKey = signingConfigs.create("release") {
            storeFile = releaseStore
            storeType = "PKCS12"
            keyAlias = "perfect-focus"
            storePassword = passwordFile.readText().trimEnd('\r', '\n')
            keyPassword = storePassword
        }
        buildTypes.getByName("release") {
            signingConfig = releaseKey
        }
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.camera:camera-camera2:1.5.1")
    implementation("androidx.camera:camera-lifecycle:1.5.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
