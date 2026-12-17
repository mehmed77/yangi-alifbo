plugins {
    id("com.android.application")
}

android {
    namespace = "uz.yangialifbo.keyboard"
    compileSdk = 36

    defaultConfig {
        // Play'dagi ilova ID (D-062): uz.yangialifbo.keyboard Play'da band; Java paketi (namespace) o'zgarmaydi
        applicationId = "uz.yangialifbo.ime"
        minSdk = 21
        targetSdk = 36
        versionCode = 21
        versionName = "2.0.1"
    }

    // Play upload kaliti: keystore/ (gitga kirmaydi; build-apk.sh bilan bir xil fayl va alias).
    // Fayl bo'lmasa release imzosiz yig'iladi (masalan CI'da) — Play'ga yuklab bo'lmaydi.
    val ks = rootProject.file("keystore/yangi-alifbo.jks")
    val ksPass = rootProject.file("keystore/parol.txt")
    signingConfigs {
        if (ks.exists() && ksPass.exists()) {
            create("upload") {
                storeFile = ks
                storePassword = ksPass.readText().trim()
                keyAlias = "yangialifbo"
                keyPassword = ksPass.readText().trim()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
    }

    // AGP 9 o'rnatilgan Kotlin izi: kotlin-stdlib bog'liqlik ro'yxati va kotlin/*.kotlin_builtins — ilovada Kotlin yo'q
    // (dex'da Kotlin klassi yo'q), Play Console'da "tashqi kutubxona" bo'lib ko'rinmasin (QAT'IY QOIDA 2)
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    packaging {
        resources.excludes += "kotlin/**"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// XAVFSIZLIK: dependencies bloki ataylab bo'sh — hech qanday tashqi kutubxona yo'q.
// Yangi kutubxona qo'shishdan oldin u INTERNET ruxsatini manifestga qo'shmasligini tekshiring
// (yig'ilgan APK'da: aapt dump permissions app-release.apk).
