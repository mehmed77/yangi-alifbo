plugins {
    id("com.android.application")
}

android {
    namespace = "uz.yangialifbo.keyboard"
    compileSdk = 36

    defaultConfig {
        applicationId = "uz.yangialifbo.keyboard"
        minSdk = 21
        targetSdk = 36
        versionCode = 16
        versionName = "1.6.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// XAVFSIZLIK: dependencies bloki ataylab bo'sh — hech qanday tashqi kutubxona yo'q.
// Yangi kutubxona qo'shishdan oldin u INTERNET ruxsatini manifestga qo'shmasligini tekshiring
// (yig'ilgan APK'da: aapt dump permissions app-release.apk).
