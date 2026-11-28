plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.tabunganku"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.tabunganku"
        minSdk = 23
        targetSdk = 35
        versionCode = 128
        versionName = "2.4.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    // FileProvider (fitur kamera di Profil)
    implementation("androidx.core:core:1.13.1")
    // RecyclerView (daftar transaksi di Beranda dan Riwayat)
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // AdMob (banner iklan di Beranda)
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}