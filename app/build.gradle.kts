plugins {
    id("com.android.application")
}

android {
    namespace = "com.moustafazaalouk.carlauncher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.moustafazaalouk.carlauncher"
        minSdk = 21
        targetSdk = 34
        versionCode = 2
        versionName = "0.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    // Apache-2.0 map view. Tiles are fetched at runtime from the OpenStreetMap tile
    // servers; no map data ships in the APK and no API key is needed.
    implementation("org.osmdroid:osmdroid-android:6.1.20")
}
