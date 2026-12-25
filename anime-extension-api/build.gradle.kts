plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.king_grey.yozora.animeextension.api"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    api(libs.rxjava)
    api(libs.jsoup)
    api(libs.injekt)
    api(libs.nanohttpd)
    api(libs.androidx.preference)
    api(libs.androidx.compose.runtime)
    api(libs.kotlinx.coroutines.android)
}
