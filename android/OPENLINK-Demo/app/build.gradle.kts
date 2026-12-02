plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.openlinkrf.mobile"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.openlinkrf.mobile"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-demo"
    }

    // Keep Java and Kotlin bytecode targets aligned for Kotlin 2.x validation.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
