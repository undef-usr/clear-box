plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.omnibox.lite"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.omnibox.lite"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "0.1-alpha"
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("../src/main/AndroidManifest.xml")
            java.srcDirs("../src/main/java")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
}
