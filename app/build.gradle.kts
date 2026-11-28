plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sky.win11launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sky.win11launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-sky"
    }

    signingConfigs {
        create("release") {
            val ksFile = rootProject.file("win11sky.jks")
            if (ksFile.exists()) {
                storeFile = ksFile
                storePassword = System.getenv("KS_PASS") ?: "win11sky123"
                keyAlias = "win11sky"
                keyPassword = System.getenv("KS_PASS") ?: "win11sky123"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val ksFile = rootProject.file("win11sky.jks")
            if (ksFile.exists()) {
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
}
