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
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ""
        }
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
