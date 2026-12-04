plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.raccoon.plushie"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.raccoon.plushie"
        minSdk = 26
        targetSdk = 35
        versionCode = 6
        versionName = "1.1"
    }

    // Release signing. The key file lives outside the repo (~/.android-keys/saveroom.jks).
    // Passwords are never stored: tools/release.sh asks for them and passes them for one build only.
    val storePass = providers.gradleProperty("saveroomStorePassword").orNull
    signingConfigs {
        create("release") {
            storeFile = file(
                providers.gradleProperty("saveroomStoreFile").orNull
                    ?: "${System.getProperty("user.home")}/.android-keys/saveroom.jks"
            )
            storePassword = storePass
            keyAlias = providers.gradleProperty("saveroomKeyAlias").orNull ?: "saveroom"
            keyPassword = providers.gradleProperty("saveroomKeyPassword").orNull ?: storePass
        }
    }

    // Two editions, same app id and signing key, so either can replace the other and keep progress.
    //   lite: no notification access, no accessibility -> installs and updates from the browser.
    //   full: adds music controls (src/full/AndroidManifest.xml) -> installed over USB.
    flavorDimensions += "edition"
    productFlavors {
        create("lite") { dimension = "edition" }
        create("full") { dimension = "edition" }
    }

    buildTypes {
        release {
            isMinifyEnabled = true          // drops unused library code (~26 MB -> ~12 MB)
            isShrinkResources = false       // MUST stay off: sprites are looked up by name at runtime
            if (storePass != null) signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
                "proguard-saveroom.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
}
