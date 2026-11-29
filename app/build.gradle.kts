plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "online.deilja.xfitv"
    compileSdk = 35
    defaultConfig {
        applicationId = "online.deilja.xfitv"
        minSdk = 23
        targetSdk = 32
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release { isMinifyEnabled = false }
    }
}
