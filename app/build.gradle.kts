plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "id.ac.polbeng.gentaindianaluthfi.gpsexample"

    // PERBAIKAN: Mengubah sintaks minorApiLevel 36.1 menjadi versi 37 langsung
    compileSdk = 37

    defaultConfig {
        applicationId = "id.ac.polbeng.gentaindianaluthfi.gpsexample"
        minSdk = 24
        // PERBAIKAN: Menyesuaikan targetSdk ke versi 37 agar optimal dengan library baru
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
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
    implementation("com.google.android.gms:play-services-location:21.2.0")
}