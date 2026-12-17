// PrismalAGSL — liquid glass for Jetpack Compose by Saurav Sajeev (styropyr0),
// https://github.com/styropyr0/PrismalAGSL, MIT licensed (see licenses/PRISMAL_LICENSE.txt).
// Vendored as an Android-only module (shared Compose sources + Android implementations).

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.styropyr0.prismal"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.ui:ui-util")
    implementation("androidx.annotation:annotation:1.9.1")
}
