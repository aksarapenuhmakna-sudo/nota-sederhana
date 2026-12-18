plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.notasederhana.app"
    compileSdk = 36

    val isPlayStore = (project.findProperty("playStore")?.toString()?.toBoolean() == true) ||
        (System.getenv("PLAY_STORE_BUILD")?.toBoolean() == true)

    defaultConfig {
        applicationId = "com.notasederhana.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 10
        versionName = "1.9"
        buildConfigField("boolean", "ENABLE_GITHUB_UPDATER", (!isPlayStore).toString())
    }

    buildFeatures {
        buildConfig = true
    }

    val ksFile = project.findProperty("keystoreFile")?.toString() ?: System.getenv("KEYSTORE_FILE")
    val ksPassword = project.findProperty("keystorePassword")?.toString() ?: System.getenv("KEYSTORE_PASSWORD")
    val ksAlias = project.findProperty("keyAlias")?.toString() ?: System.getenv("KEY_ALIAS")
    val ksKeyPassword = project.findProperty("keyPassword")?.toString() ?: System.getenv("KEY_PASSWORD")

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            if (!ksFile.isNullOrBlank()) {
                storeFile = file(ksFile)
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!ksFile.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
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
