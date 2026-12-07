import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Play Store imzası: anahtar ve şifreler projenin DIŞINDA, AcikArttirma/imza/ klasöründe durur
// (GitHub'a asla gitmez). keystore.properties yoksa release derlemesi geçici olarak debug anahtarıyla
// imzalanır; o dosya sadece bilgisayarda denemek içindir, Play Store kabul etmez.
val imzaKlasoru = rootProject.file("../imza")
val imzaAyari = File(imzaKlasoru, "keystore.properties")
val imzaBilgisi = Properties().apply { if (imzaAyari.exists()) imzaAyari.inputStream().use { load(it) } }

android {
    namespace = "com.acikarttirma.oyun"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.acikarttirma.oyun"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (imzaAyari.exists()) {
            create("upload") {
                storeFile = File(imzaKlasoru, imzaBilgisi.getProperty("storeFile"))
                storePassword = imzaBilgisi.getProperty("storePassword")
                keyAlias = imzaBilgisi.getProperty("keyAlias")
                keyPassword = imzaBilgisi.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (imzaAyari.exists()) signingConfigs.getByName("upload") else signingConfigs.getByName("debug")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}