plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.licham.viet"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.licham.viet"
        minSdk = 26
        targetSdk = 35
        val ciRun = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
        versionCode = ciRun?.let { 12 + it } ?: 12
        versionName = ciRun?.let { "7.3.$it" } ?: "7.3"
        ndk {
            // Chỉ giữ kiến trúc ARM cho điện thoại; thêm "armeabi-v7a" nếu còn máy 32-bit
            abiFilters += listOf("arm64-v8a")
        }
    }
    signingConfigs {
        create("ciSigning") {
            val ksPath = System.getenv("KEYSTORE_PATH")
            val ksFile = ksPath?.takeIf { it.isNotBlank() }?.let { file(it) }
            if (ksFile != null && ksFile.exists()) {
                storeFile = ksFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        debug {
            val ksFile = System.getenv("KEYSTORE_PATH")
                ?.takeIf { it.isNotBlank() }
                ?.let { file(it) }
            if (ksFile != null && ksFile.exists()) {
                signingConfig = signingConfigs.getByName("ciSigning")
            }
        }
        release {
            val ksFile = System.getenv("KEYSTORE_PATH")
                ?.takeIf { it.isNotBlank() }
                ?.let { file(it) }
            if (ksFile != null && ksFile.exists()) {
                signingConfig = signingConfigs.getByName("ciSigning")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    testImplementation("junit:junit:4.13.2")
}
