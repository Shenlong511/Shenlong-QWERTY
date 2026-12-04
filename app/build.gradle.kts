plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

fun secret(name: String): String? =
    System.getenv(name) ?: (project.findProperty(name) as String?)

android {
    namespace = "com.shenlong.qwerty"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.shenlong.qwerty"
        minSdk = 24
        targetSdk = 34
        versionCode = 6
        versionName = "1.1.4"
    }

    signingConfigs {
        create("release") {
            val path = secret("KEYSTORE_PATH")
            if (path != null && file(path).exists()) {
                storeFile = file(path)
                storePassword = secret("KEYSTORE_PASSWORD")
                keyAlias = secret("KEY_ALIAS")
                keyPassword = secret("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            val releaseSigning = signingConfigs.getByName("release")
            // Si no hay keystore (por ejemplo en pruebas locales) se firma con la llave debug
            signingConfig = if (releaseSigning.storeFile != null) releaseSigning
            else signingConfigs.getByName("debug")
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
