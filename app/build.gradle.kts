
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
        versionCode = 129
        versionName = "2.5.0"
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
    // FileProvider
    implementation("androidx.core:core:1.13.1")

    // AppCompat & Material
    implementation(libs.appcompat)
    implementation(libs.material)

    // RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // AdMob
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    // Google ML Kit - Pembaca teks pada foto struk (OCR)
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
