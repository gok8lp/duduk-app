import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 yerleşik Kotlin desteği kullanır; ayrıca kotlin-android eklentisi gerekmez.
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release imzası: anahtar ve parola depoda TUTULMAZ. Yol, DUDUK_KEYSTORE_PROPS ortam değişkeninden
// (keystore.properties, git dışında) ya da
// proje kökündeki keystore.properties dosyasından okunur (.gitignore'da). Bulunamazsa release imzasız üretilir.
val imzaOzellikDosyasi: File? = (System.getenv("DUDUK_KEYSTORE_PROPS")?.let { File(it) } ?: rootProject.file("keystore.properties"))
    .takeIf { it.isFile }
val imzaOzellikleri = Properties().apply { imzaOzellikDosyasi?.inputStream()?.use { load(it) } }

android {
    namespace = "com.flugel.duduk"
    compileSdk = libs.versions.compileSdk.get().toInt()
    buildToolsVersion = libs.versions.buildTools.get()

    defaultConfig {
        applicationId = "com.flugel.duduk"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 7
        versionName = "0.4.1"
    }

    signingConfigs {
        imzaOzellikDosyasi?.let { ozellikDosyasi ->
            create("release") {
                // storeFile göreli verilirse keystore.properties dosyasının klasörüne göre çözülür.
                val depoYolu = imzaOzellikleri.getProperty("storeFile")
                storeFile = File(depoYolu).let { if (it.isAbsolute) it else File(ozellikDosyasi.parentFile, depoYolu) }
                storePassword = imzaOzellikleri.getProperty("storePassword")
                keyAlias = imzaOzellikleri.getProperty("keyAlias")
                keyPassword = imzaOzellikleri.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Varsayılan debug imzası: ~/.android/debug.keystore
            isMinifyEnabled = false
        }
        release {
            // Performans: debug derlemesi (yorumlanan kod, Compose canlı düzenleme kancaları, R8 yok) telefonda kasar.
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.all {
            // Testler canlı istek atmaz; docs/samples altındaki örnek yanıtları okur.
            it.systemProperty("duduk.samples", rootProject.file("docs/samples").absolutePath)
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    // Yandan yüklenen APK'da da Compose/AndroidX ve uygulama başlangıç profillerinin (baseline-prof.txt)
    // ilk açılışta AOT derlenmesini sağlar (Play Store olmadan bulut profili gelmez).
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.haze)
    implementation(libs.haze.blur)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
