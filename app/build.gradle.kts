plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.zero.browser"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zero.browser"
        minSdk = 26
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

dependencies {
    implementation("org.mozilla.geckoview:geckoview:161.0.20261118180411")
}
